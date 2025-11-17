package br.com.flinformatica.sistema_controle_equipamentos.controllers;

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

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoManutencao;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoManutencao;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.HistoricoManutencaoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/historico-manutencao")
@RequiredArgsConstructor
public class HistoricoManutencaoController {
	
	private final HistoricoManutencaoService manutencaoService;

	
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarHistoricoManutencao request) {
		manutencaoService.cadastrar(request);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}
	
	@GetMapping("/listar")	
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page, @RequestParam int id){		
		return ResponseEntity.status(HttpStatus.OK).body(manutencaoService.listarPorPagina(limit, page, id));
	} 
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<HistoricoManutencaoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(manutencaoService.buscarPorId(id));
	}
	
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarHistoricoManutencao request){
		manutencaoService.atualizar(request);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();		
	}
	
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id){
		manutencaoService.excluir(id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
}
