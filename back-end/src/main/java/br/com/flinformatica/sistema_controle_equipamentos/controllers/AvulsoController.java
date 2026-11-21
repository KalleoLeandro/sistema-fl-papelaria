package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.ApiError;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.schemas.DefaultErrorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.AvulsoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/ordens-servico")
@RequiredArgsConstructor
@Tag(name = "Ordem de serviço", description = "Endpoints de ordens de serviço")
public class AvulsoController {
	
	private final AvulsoService avulsoService;
    @PutMapping("/{id}/concluir")
    public ResponseEntity<Void> concluir(@PathVariable int id,
            @jakarta.validation.Valid @RequestBody br.com.flinformatica.sistema_controle_equipamentos.models.requests.ConcluirAvulsoRequest request) {
        avulsoService.concluir(id, request);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/quadro")
    public ResponseEntity<java.util.List<AvulsoResponse>> listarQuadro() {
        return ResponseEntity.ok(avulsoService.listarQuadro());
    }
    @PutMapping("/quadro/{id}/status")
    public ResponseEntity<Void> moverNoQuadro(@PathVariable int id, @RequestParam int status,
            @RequestBody StatusRequest request) {
        avulsoService.moverNoQuadro(id, status, request.getMotivo_cancelamento());
        return ResponseEntity.noContent().build();
    }
		
	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 * @return resultado da operacao.
	 */
	@PostMapping("/cadastrar")
	@Operation(summary = "Cadastra um ordem de serviço", description = "Cria um nova ordem de serviço.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "201", description = "Ordem de serviço cadastrada com sucesso", content = @Content),
			@ApiResponse(responseCode = "400", description = "Requisicao invalida", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<Integer> cadastrar(@jakarta.validation.Valid @RequestBody CadastrarAvulsoRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(avulsoService.cadastrar(request));
	}
	
	/**
	 * Executa o metodo listarTodasPorPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @return resultado da operacao.
	 */
	@GetMapping("/listar")
	@Operation(summary = "Lista ordens de serviço paginados", description = "Retorna ordens de serviço com paginacao.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "200", description = "Ordens de serviço listadas com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Map.class))),
			@ApiResponse(responseCode = "400", description = "Parametros de paginacao invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate inicio,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fim) {
		return ResponseEntity.status(HttpStatus.OK).body(avulsoService.listarPorPagina(limit, page, new PeriodoListagem(inicio, fim)));
	}
	
	/**
	 * Executa o metodo listarTodasPorAtributoEPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param pesquisa valor do parametro pesquisa.
	 * @param tipoConsulta valor do parametro tipoConsulta.
	 * @return resultado da operacao.
	 */
	@GetMapping("/listar-com-pesquisa")
	@Operation(summary = "Lista ordens de serviço com pesquisa", description = "Retorna ordens de serviço filtrados por pesquisa e tipo de consulta.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "200", description = "Ordens de serviço listadas com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Map.class))),
			@ApiResponse(responseCode = "400", description = "Parametros de pesquisa invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<Map<String, Object>> listarTodasPorAtributoEPagina(@RequestParam int limit, @RequestParam int page,
			@RequestParam String pesquisa, @RequestParam String tipoConsulta,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate inicio,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fim) {
		return ResponseEntity.status(HttpStatus.OK).body(avulsoService.listarPorAtributoEPagina(limit, page, pesquisa, tipoConsulta, new PeriodoListagem(inicio, fim)));
	} 
	
	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	@GetMapping("/buscar-por-id/{id}")
	@Operation(summary = "Busca ordem de serviço por id", description = "Retorna os dados de um ordem de serviço específica.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "200", description = "Ordem de serviço encontrada com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AvulsoResponse.class))),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "404", description = "Ordem de serviço não encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<AvulsoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(avulsoService.buscarPorId(id));
	}
	
	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 * @return resultado da operacao.
	 */
	@PutMapping("/atualizar")
	@Operation(summary = "Atualiza um ordem de serviço", description = "Atualiza os dados de um ordem de serviço existente.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "204", description = "Ordem de serviço atualizada com sucesso", content = @Content),
			@ApiResponse(responseCode = "400", description = "Requisicao invalida", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "404", description = "Ordem de serviço não encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarAvulsoRequest request){
		avulsoService.atualizar(request);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();		
	}
	
	/**
	 * Executa o metodo alterarStatus.
	 * @param id valor do parametro id.
	 * @param status valor do parametro status.
	 * @param request valor do parametro request.
	 * @return resultado da operacao.
	 */
	@PutMapping("alterar-status")
	@Operation(summary = "Altera o status do ordem de serviço", description = "Atualiza o status de um ordem de serviço e registra o motivo de cancelamento quando informado.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "204", description = "Status alterado com sucesso", content = @Content),
			@ApiResponse(responseCode = "400", description = "Requisicao invalida", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "404", description = "Ordem de serviço não encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<Void> alterarStatus(@RequestParam int id, @RequestParam int status, @RequestBody StatusRequest request) {
		avulsoService.alterarStatus(id, status, request.getMotivo_cancelamento());
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	/**
	 * Executa o metodo excluirPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	@DeleteMapping("/excluir/{id}")
	@Operation(summary = "Exclui um ordem de serviço", description = "Remove um ordem de serviço pelo identificador.")
	@ApiResponses(value = {
			@ApiResponse(responseCode = "204", description = "Ordem de serviço excluída com sucesso", content = @Content),
			@ApiResponse(responseCode = "401", description = "Sessao invalida ou expirada", content = @Content),
			@ApiResponse(responseCode = "404", description = "Ordem de serviço não encontrada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))),
			@ApiResponse(responseCode = "500", description = "Erro interno", content = @Content(mediaType = "application/json", schema = @Schema(implementation = DefaultErrorResponse.class))) })
	public ResponseEntity<Void> excluirPorId(@PathVariable int id){
		avulsoService.excluir(id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

}

