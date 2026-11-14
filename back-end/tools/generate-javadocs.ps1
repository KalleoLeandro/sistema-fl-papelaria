function Get-Indentation {
    param([string]$Line)

    if ($Line -match '^(\s*)') {
        return $matches[1]
    }

    return ''
}

function Get-MethodName {
    param(
        [string]$Signature,
        [string]$ClassName
    )

    $normalized = ($Signature -replace '\s+', ' ').Trim()

    if ($normalized -match "(?<name>$ClassName)\s*\(") {
        return $matches['name']
    }

    if ($normalized -match '(?<name>[A-Za-z_][A-Za-z0-9_]*)\s*\(') {
        return $matches['name']
    }

    return $null
}

function Get-ParameterDocs {
    param([string]$Signature)

    $normalized = ($Signature -replace '\s+', ' ').Trim()
    $openParen = $normalized.IndexOf('(')
    $closeParen = $normalized.LastIndexOf(')')

    if ($openParen -lt 0 -or $closeParen -le $openParen) {
        return @()
    }

    $paramBlock = $normalized.Substring($openParen + 1, $closeParen - $openParen - 1).Trim()
    if ([string]::IsNullOrWhiteSpace($paramBlock)) {
        return @()
    }

    $parts = New-Object System.Collections.Generic.List[string]
    $current = ''
    $genericDepth = 0
    $annotationDepth = 0

    foreach ($char in $paramBlock.ToCharArray()) {
        switch ($char) {
            '<' { $genericDepth++ }
            '>' { if ($genericDepth -gt 0) { $genericDepth-- } }
            '(' { $annotationDepth++ }
            ')' { if ($annotationDepth -gt 0) { $annotationDepth-- } }
        }

        if ($char -eq ',' -and $genericDepth -eq 0 -and $annotationDepth -eq 0) {
            $parts.Add($current)
            $current = ''
            continue
        }

        $current += $char
    }

    if (-not [string]::IsNullOrWhiteSpace($current)) {
        $parts.Add($current)
    }

    $params = @()
    foreach ($part in $parts) {
        $cleaned = ($part.Trim() `
            -replace '@[A-Za-z_][A-Za-z0-9_]*(\([^)]*\))?\s*', '' `
            -replace '\bfinal\s+', '' `
            -replace '\s+', ' ').Trim()

        if ([string]::IsNullOrWhiteSpace($cleaned)) {
            continue
        }

        $tokens = $cleaned.Split(' ')
        $paramName = $tokens[-1]
        $params += "@param $paramName valor do parametro $paramName."
    }

    return $params
}

function Get-ThrowsDocs {
    param([string]$Signature)

    $normalized = ($Signature -replace '\s+', ' ').Trim()
    if ($normalized -notmatch '\bthrows\s+(?<throws>[^;{]+)') {
        return @()
    }

    $exceptions = $matches['throws'].Split(',') | ForEach-Object { $_.Trim() } | Where-Object { $_ }
    return $exceptions | ForEach-Object { "@throws $_ em caso de falha na execucao." }
}

function Get-ReturnDoc {
    param(
        [string]$Signature,
        [string]$ClassName,
        [string]$MethodName
    )

    $normalized = ($Signature -replace '\s+', ' ').Trim()
    if ($MethodName -eq $ClassName) {
        return $null
    }

    if ($normalized -match '\)\s*:\s*') {
        return '@return resultado da operacao.'
    }

    if ($normalized -match '\bvoid\s+' + [regex]::Escape($MethodName) + '\s*\(') {
        return $null
    }

    return '@return resultado da operacao.'
}

function Get-SummaryLine {
    param(
        [string]$MethodName,
        [string]$ClassName
    )

    if ($MethodName -eq $ClassName) {
        return "Cria uma nova instancia de $ClassName."
    }

    return "Executa o metodo $MethodName."
}

function Test-IsGeneratedJavadoc {
    param([string[]]$BlockLines)

    $joined = ($BlockLines -join "`n")
    return $joined -match 'Executa o metodo ' -or
        $joined -match 'Executa a operacao ' -or
        $joined -match 'Cria uma nova instancia de '
}

function Build-Javadoc {
    param(
        [string]$Signature,
        [string]$Indentation,
        [string]$ClassName
    )

    $methodName = Get-MethodName -Signature $Signature -ClassName $ClassName
    if (-not $methodName) {
        return @()
    }

    $doc = New-Object System.Collections.Generic.List[string]
    $doc.Add("$Indentation/**")
    $doc.Add("$Indentation * $(Get-SummaryLine -MethodName $methodName -ClassName $ClassName)")

    foreach ($paramDoc in (Get-ParameterDocs -Signature $Signature)) {
        $doc.Add("$Indentation * $paramDoc")
    }

    $returnDoc = Get-ReturnDoc -Signature $Signature -ClassName $ClassName -MethodName $methodName
    if ($returnDoc) {
        $doc.Add("$Indentation * $returnDoc")
    }

    foreach ($throwsDoc in (Get-ThrowsDocs -Signature $Signature)) {
        $doc.Add("$Indentation * $throwsDoc")
    }

    $doc.Add("$Indentation */")
    return $doc
}

function Test-IsMethodStart {
    param(
        [string]$Line,
        [string]$ClassName
    )

    $trimmed = $Line.Trim()
    if ([string]::IsNullOrWhiteSpace($trimmed)) {
        return $false
    }

    if ($trimmed.StartsWith('@') -or $trimmed.StartsWith('//') -or $trimmed.StartsWith('/*') -or $trimmed.StartsWith('*')) {
        return $false
    }

    if ($trimmed -notmatch '\(') {
        return $false
    }

    if ($trimmed -match '^(if|for|while|switch|catch|return|throw|new|else)\b') {
        return $false
    }

    if ($trimmed -match '\b(class|interface|enum|record)\b') {
        return $false
    }

    if ($trimmed -match '=\s*[^;]*\(' -or $trimmed -match '->') {
        return $false
    }

    if ($trimmed -match '^(public|protected|private|static|final|synchronized|abstract|default|native|strictfp)\b') {
        return $true
    }

    if ($trimmed -match "^$ClassName\s*\(") {
        return $true
    }

    if ($trimmed -match '^[A-Za-z0-9_<>\[\], ?.@]+\s+[A-Za-z_][A-Za-z0-9_]*\s*\(') {
        return $true
    }

    return $false
}

function Get-PreviousSignificantLine {
    param([System.Collections.Generic.List[string]]$Output)

    for ($i = $Output.Count - 1; $i -ge 0; $i--) {
        $line = $Output[$i].Trim()
        if (-not [string]::IsNullOrWhiteSpace($line)) {
            return $line
        }
    }

    return ''
}

$files = Get-ChildItem -Path 'src/main/java' -Filter '*.java' -Recurse

foreach ($file in $files) {
    $className = [System.IO.Path]::GetFileNameWithoutExtension($file.Name)
    $lines = Get-Content -Path $file.FullName
    $output = New-Object System.Collections.Generic.List[string]
    $pendingAnnotations = New-Object System.Collections.Generic.List[string]
    $insideBlockComment = $false

    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        $trimmed = $line.Trim()

        if ($insideBlockComment) {
            $output.Add($line)
            if ($trimmed -match '\*/') {
                $insideBlockComment = $false
            }
            continue
        }

        if ($trimmed.StartsWith('/**')) {
            $blockLines = New-Object System.Collections.Generic.List[string]
            $blockLines.Add($line)

            while ($trimmed -notmatch '\*/' -and $i + 1 -lt $lines.Count) {
                $i++
                $line = $lines[$i]
                $trimmed = $line.Trim()
                $blockLines.Add($line)
            }

            if (-not (Test-IsGeneratedJavadoc -BlockLines $blockLines)) {
                foreach ($blockLine in $blockLines) {
                    $output.Add($blockLine)
                }
            }
            continue
        }

        if ($trimmed.StartsWith('/*')) {
            $output.Add($line)
            if ($trimmed -notmatch '\*/') {
                $insideBlockComment = $true
            }
            continue
        }

        if ($trimmed.StartsWith('@')) {
            $pendingAnnotations.Add($line)
            continue
        }

        if (Test-IsMethodStart -Line $line -ClassName $className) {
            $signatureLines = New-Object System.Collections.Generic.List[string]
            $signatureLines.Add($line)
            $endIndex = $i

            while ($endIndex + 1 -lt $lines.Count -and ($signatureLines[-1].Trim() -notmatch '[;{]$')) {
                $endIndex++
                $signatureLines.Add($lines[$endIndex])
            }

            $signature = ($signatureLines -join ' ')
            $insertJavadoc = $true

            $previousSignificant = Get-PreviousSignificantLine -Output $output
            if ($previousSignificant -eq '*/') {
                $insertJavadoc = $false
            }

            if ($insertJavadoc) {
                $indentation = if ($pendingAnnotations.Count -gt 0) { Get-Indentation $pendingAnnotations[0] } else { Get-Indentation $line }
                foreach ($docLine in (Build-Javadoc -Signature $signature -Indentation $indentation -ClassName $className)) {
                    $output.Add($docLine)
                }
            }

            foreach ($annotation in $pendingAnnotations) {
                $output.Add($annotation)
            }
            $pendingAnnotations.Clear()

            foreach ($signatureLine in $signatureLines) {
                $output.Add($signatureLine)
            }

            $i = $endIndex
            continue
        }

        foreach ($annotation in $pendingAnnotations) {
            $output.Add($annotation)
        }
        $pendingAnnotations.Clear()
        $output.Add($line)
    }

    foreach ($annotation in $pendingAnnotations) {
        $output.Add($annotation)
    }

    Set-Content -Path $file.FullName -Value $output
}
