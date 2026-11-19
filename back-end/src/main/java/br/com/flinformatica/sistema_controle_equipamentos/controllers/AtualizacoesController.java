package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService;
import br.com.flinformatica.sistema_controle_equipamentos.services.PortalChamadoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class AtualizacoesController {
    private final AtualizacoesService atualizacoes;
    private final PortalChamadoService portal;

    @GetMapping(value = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL','USER')")
    public SseEmitter equipe(HttpServletResponse response) throws IOException {
        preparar(response);
        return atualizacoes.conectar(null);
    }

    @GetMapping(value = "/portal/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasRole('CLIENTE')")
    public SseEmitter portal(HttpServletResponse response) throws IOException {
        int empresa = ((Number) portal.contexto().get("id_empresa")).intValue();
        preparar(response);
        return atualizacoes.conectar(empresa);
    }

    private void preparar(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
    }
}
