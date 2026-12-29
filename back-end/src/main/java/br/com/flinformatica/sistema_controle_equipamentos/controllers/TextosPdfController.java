package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/config/textos-pdf")
@PreAuthorize("hasAnyRole('ADMIN','DEV')")
@RequiredArgsConstructor
public class TextosPdfController {
    private final JdbcTemplate jdbc;
    public enum Tipo { ORDEM_SERVICO, VENDA, ORCAMENTO }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL','USER')")
    public Map<String, String> buscar() {
        Map<String, String> textos = new TreeMap<>();
        for (Tipo tipo : Tipo.values()) textos.put(tipo.name(), "");
        jdbc.query("SELECT tipo_documento, texto FROM textos_padrao_pdf", rs -> {
            textos.put(rs.getString(1), rs.getString(2));
        });
        return textos;
    }

    @PutMapping
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salvar(@RequestBody Map<String, String> textos) {
        if (textos.size() != Tipo.values().length)
            throw new DefaultErrorException("Informe os três tipos de documento.", HttpStatus.BAD_REQUEST);
        for (Tipo tipo : Tipo.values()) {
            String texto = textos.get(tipo.name());
            if (texto == null || texto.getBytes(StandardCharsets.UTF_8).length > 65535)
                throw new DefaultErrorException("Texto ausente ou acima de 65.535 bytes para " + tipo, HttpStatus.BAD_REQUEST);
            jdbc.update("""
                INSERT INTO textos_padrao_pdf (tipo_documento, texto) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE texto = ?
                """, tipo.name(), texto, texto);
        }
    }
}
