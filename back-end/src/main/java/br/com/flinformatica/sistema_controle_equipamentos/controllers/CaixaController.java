package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ContagemDinheiro;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoCaixaResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoPagamentoResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaFechamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoDiaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/caixa")
@RequiredArgsConstructor
@Tag(name = "Caixa", description = "Resumo diario e historico de fechamentos do caixa")
public class CaixaController {

	private final FluxoComercialService fluxoComercialService;

	@GetMapping("/contagem")
    public List<ContagemDinheiro> contagem() {
        return fluxoComercialService.contagem();
    }

    @org.springframework.web.bind.annotation.PutMapping("/contagem")
    public ResponseEntity<Void> salvarContagem(@RequestBody List<ContagemDinheiro> itens) {
        fluxoComercialService.salvarContagem(itens);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/historico/{dia}")
    public HistoricoCaixaResponse historico(@PathVariable LocalDate dia) {
        return fluxoComercialService.historicoCaixa(dia);
    }

    @GetMapping("/validar-pendencias")
    public void validarPendencias() {
        fluxoComercialService.validarPendenciasCaixa();
    }

    @GetMapping("/resumo-dia")
	@Operation(summary = "Retorna o resumo do caixa do dia")
	public ResponseEntity<CaixaResumoDiaResponse> resumoDia() {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.buscarResumoCaixaDia());
	}

	@GetMapping("/pendentes/{dia}")
    public List<CaixaResumoPagamentoResponse> pendente(@PathVariable LocalDate dia) {
        return fluxoComercialService.conferirPendente(dia);
    }

    @PostMapping("/reabrir")
    public ResponseEntity<Void> reabrir(@RequestBody FecharCaixaRequest request) {
        fluxoComercialService.reabrirCaixa(request.getData_referencia());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/fechar")
	@Operation(summary = "Fecha o caixa do dia e registra eventual quebra")
	public ResponseEntity<CaixaFechamentoResponse> fechar(@RequestBody FecharCaixaRequest request) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.fecharCaixa(request));
	}
}
