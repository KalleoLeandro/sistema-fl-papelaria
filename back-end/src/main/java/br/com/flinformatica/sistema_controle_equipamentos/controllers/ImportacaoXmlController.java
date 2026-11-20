package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.Map;
import br.com.flinformatica.sistema_controle_equipamentos.services.ImportacaoXmlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/importacoes-xml")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL')")
public class ImportacaoXmlController {
    private final ImportacaoXmlService service;

    @PostMapping(value = "/cadastros/{tipo}/previa", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacaoXmlService.Cadastro previaCadastro(@PathVariable ImportacaoXmlService.TipoCadastro tipo,
                                                        @RequestPart MultipartFile arquivo) {
        return service.previaCadastro(arquivo, tipo);
    }

    @PostMapping(value = "/cadastros/{tipo}/confirmar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacaoXmlService.Cadastro confirmarCadastro(@PathVariable ImportacaoXmlService.TipoCadastro tipo,
                                                            @RequestPart MultipartFile arquivo,
                                                            @RequestPart br.com.flinformatica.sistema_controle_equipamentos.models.dto.NotaFiscalXml.Pessoa dados) {
        if (dados == null) throw new br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException("Informe os dados do cadastro.", org.springframework.http.HttpStatus.BAD_REQUEST);
        return service.confirmarCadastro(arquivo, tipo, dados);
    }

    @PostMapping(value = "/previa", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacaoXmlService.Previa previa(@RequestPart MultipartFile arquivo,
            @RequestPart(required = false) Map<Integer, String> codigosBarras) {
        return service.previa(arquivo, codigosBarras);
    }

    @PostMapping(value = "/confirmar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportacaoXmlService.Resultado confirmar(@RequestPart MultipartFile arquivo,
                                                   @Valid @RequestPart ImportacaoXmlService.Confirmacao dados) {
        return service.confirmar(arquivo, dados);
    }
}
