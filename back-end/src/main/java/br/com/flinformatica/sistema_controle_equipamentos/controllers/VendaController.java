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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AprovarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;
import br.com.flinformatica.sistema_controle_equipamentos.services.VendaOperacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/vendas")
@RequiredArgsConstructor
@Tag(name = "Vendas", description = "Fluxo de aprovacao de orcamentos e geracao de vendas")
public class VendaController {

	private final FluxoComercialService fluxoComercialService;
	private final VendaOperacaoService operacoes;

	@PostMapping("/aprovar-orcamento")
	@Operation(summary = "Aprova um orcamento e converte em venda")
	public ResponseEntity<VendaResponse> aprovarOrcamento(
            @RequestHeader(VendaOperacaoService.CABECALHO) String chave,
            @RequestBody AprovarOrcamentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(operacoes.executar(chave, "APROVAR_ORCAMENTO", request,
                () -> fluxoComercialService.aprovarOrcamento(request)));
	}

	@GetMapping("/por-os/{id}")
 public ResponseEntity<VendaResponse> buscarPorOs(@PathVariable int id){return ResponseEntity.ok(fluxoComercialService.buscarVendaPorOs(id));}

 @PostMapping("/os/{id}/concluir-sem-cobranca")
 public ResponseEntity<Boolean> concluirChamadoSemCobranca(@PathVariable int id) {
     return ResponseEntity.ok(fluxoComercialService.concluirChamadoSemCobranca(id));
 }

 @PostMapping("/os/{id}/rascunho")
 public ResponseEntity<VendaResponse> salvarRascunho(@PathVariable int id,
         @RequestHeader(VendaOperacaoService.CABECALHO) String chave,
         @RequestBody CriarVendaRequest request) {
     return ResponseEntity.ok(operacoes.executar(chave, "RASCUNHO_OS:" + id, request,
             () -> fluxoComercialService.salvarRascunhoOs(id, request)));
 }

	@PostMapping("/criar")
	@Operation(summary = "Cria uma venda direta, independente de orcamento")
	public ResponseEntity<VendaResponse> criar(
            @RequestHeader(VendaOperacaoService.CABECALHO) String chave,
            @RequestBody CriarVendaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(operacoes.executar(chave, "CRIAR_OU_FINALIZAR", request,
                () -> fluxoComercialService.criarVenda(request)));
	}

	@GetMapping("/buscar-por-id/{id}")
	@Operation(summary = "Busca uma venda por id")
	public ResponseEntity<VendaResponse> buscarPorId(@PathVariable int id) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.buscarVendaPorId(id));
	}

	@PutMapping("/atualizar")
	@Operation(summary = "Atualiza uma venda")
	public ResponseEntity<VendaResponse> atualizar(
            @RequestHeader(VendaOperacaoService.CABECALHO) String chave,
            @RequestBody AtualizarVendaRequest request) {
        return ResponseEntity.ok(operacoes.executar(chave, "EDITAR_VENDA", request,
                () -> fluxoComercialService.atualizarVenda(request)));
	}

	@GetMapping("/listar")
	@Operation(summary = "Lista vendas de forma paginada")
	public ResponseEntity<?> listar(
			@RequestParam(defaultValue = "10") int limit,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(required = false) String pesquisa,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate inicio,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fim) {
		return ResponseEntity.status(HttpStatus.OK).body(fluxoComercialService.listarVendasPorPagina(limit, page, pesquisa, new PeriodoListagem(inicio, fim)));
	}
}

