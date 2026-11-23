package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.services.OrdemServicoTmaService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class OrdemServicoTmaController {
    private final OrdemServicoTmaService tma;

    @GetMapping("/dashboard/tma-os")
    public List<OrdemServicoTmaService.TmaDiario> grafico() {
        return tma.ultimosTrintaDias();
    }

    @GetMapping("/ordens-servico/{id}/bloqueios")
    public List<OrdemServicoTmaService.Bloqueio> historico(@PathVariable int id) {
        return tma.historico(id);
    }

    @PostMapping("/ordens-servico/{id}/bloqueios")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bloquear(@PathVariable int id, @RequestBody BloquearRequest request) {
        tma.bloquear(id, request.motivo());
    }

    @PutMapping("/ordens-servico/{id}/bloqueios/encerrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desbloquear(@PathVariable int id) {
        tma.desbloquear(id);
    }

    public record BloquearRequest(String motivo) {}
}
