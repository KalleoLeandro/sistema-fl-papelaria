package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;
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

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ServicoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.ServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/servicos")
@RequiredArgsConstructor
@Tag(name = "Servicos", description = "Endpoints de cadastro e consulta de servicos")
public class ServicoController {

	private final ServicoService servicoService;

	@PostMapping("/cadastrar")
	@Operation(summary = "Cadastra um servico")
	public ResponseEntity<Integer> cadastrar(@RequestBody CadastrarServicoRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(servicoService.cadastrar(request));
	}

	@GetMapping("/listar")
	@Operation(summary = "Lista servicos paginados")
	public ResponseEntity<Map<String, Object>> listar(@RequestParam int limit, @RequestParam int page,
			@RequestParam(defaultValue = "") String pesquisa) {
		return ResponseEntity.status(HttpStatus.OK).body(servicoService.listarPorPagina(limit, page, pesquisa.trim()));
	}

	@GetMapping("/listar-ativos")
	@Operation(summary = "Lista servicos ativos")
	public ResponseEntity<List<ServicoResponse>> listarAtivos() {
		return ResponseEntity.status(HttpStatus.OK).body(servicoService.listarAtivos());
	}

	@GetMapping("/buscar-por-codigo/{codigo}")
	@Operation(summary = "Busca um servico por codigo")
	public ResponseEntity<ServicoResponse> buscarPorCodigo(@PathVariable int codigo) {
		return ResponseEntity.status(HttpStatus.OK).body(servicoService.buscarPorCodigo(codigo));
	}

	@PutMapping("/atualizar")
	@Operation(summary = "Atualiza um servico")
	public ResponseEntity<Void> atualizar(@jakarta.validation.Valid @RequestBody AtualizarServicoRequest request) {
		servicoService.atualizar(request);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

	@DeleteMapping("/excluir/{codigo}")
	@Operation(summary = "Exclui um servico")
	public ResponseEntity<Void> excluir(@PathVariable int codigo) {
		servicoService.excluir(codigo);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
}

