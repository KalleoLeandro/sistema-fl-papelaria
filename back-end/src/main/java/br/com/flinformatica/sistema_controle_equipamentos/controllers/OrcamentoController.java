package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarItensOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoPdvRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.ReabrirOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/orcamentos")
@RequiredArgsConstructor
@Tag(name = "Orcamentos", description = "Fluxo de geracao e manutencao de orcamentos")
public class OrcamentoController {

	private final FluxoComercialService fluxoComercialService;

	@GetMapping("/buscar-por-id/{id}")
	@Operation(summary = "Busca um orcamento por id")
	public ResponseEntity<OrcamentoResponse> buscarPorId(@PathVariable int id) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.buscarOrcamentoPorId(id));
	}

	@GetMapping("/buscar-por-origem")
	@Operation(summary = "Busca o orcamento vinculado a um atendimento, manutencao ou avulso")
	public ResponseEntity<OrcamentoResponse> buscarPorOrigem(@RequestParam String origemTipo, @RequestParam int origemId) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.buscarOrcamentoPorOrigem(origemTipo, origemId));
	}

	@GetMapping("/listar")
	@Operation(summary = "Lista orcamentos de forma paginada")
	public ResponseEntity<?> listar(
			@RequestParam(defaultValue = "10") int limit,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(required = false) String pesquisa,
			@RequestParam(required = false) String origemTipo,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate inicio,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fim) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.listarOrcamentosPorPagina(limit, page, pesquisa, origemTipo, new PeriodoListagem(inicio, fim)));
	}

	@PostMapping("/criar-com-itens")
    public ResponseEntity<OrcamentoResponse> criarComItens(@RequestBody AtualizarItensOrcamentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fluxoComercialService.criarOrcamentoComItens(request));
    }

    @PostMapping("/criar")
	@Operation(summary = "Cria um orcamento livre ou vinculado a uma origem")
	public ResponseEntity<OrcamentoResponse> criar(@RequestBody(required = false) CriarOrcamentoRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(fluxoComercialService.criarOrcamento(request));
	}

	@PostMapping("/criar-pdv")
	@Operation(summary = "Cria um orcamento para o modulo PDV")
	public ResponseEntity<OrcamentoResponse> criarPdv(@RequestBody(required = false) CriarOrcamentoPdvRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(fluxoComercialService.criarOrcamentoPdv(request));
	}

	@PutMapping("/atualizar-itens")
	@Operation(summary = "Atualiza os itens e totais do orcamento")
	public ResponseEntity<OrcamentoResponse> atualizarItens(@RequestBody AtualizarItensOrcamentoRequest request) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.atualizarItens(request));
	}

    @PutMapping("/{id}/aprovar-os")
    public OrcamentoResponse aprovarOs(@PathVariable int id) {
        return fluxoComercialService.aprovarOrcamentoOs(id);
    }

	@PutMapping("/rejeitar")
	@Operation(summary = "Rejeita o orcamento e cancela a origem quando aplicavel")
	public ResponseEntity<OrcamentoResponse> rejeitar(@RequestBody RejeitarOrcamentoRequest request) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.rejeitarOrcamento(request));
	}

	@PutMapping("/reabrir")
	@Operation(summary = "Reabre um orcamento rejeitado de atendimento")
	public ResponseEntity<OrcamentoResponse> reabrir(@RequestBody ReabrirOrcamentoRequest request) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.reabrirOrcamento(request));
	}
}

