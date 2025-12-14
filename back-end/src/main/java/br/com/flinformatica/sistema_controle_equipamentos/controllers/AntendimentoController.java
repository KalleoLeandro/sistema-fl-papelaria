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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtendimentoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/atendimento")
@RequiredArgsConstructor
public class AntendimentoController {
	
	private final AtendimentoService atendimentoService;
	
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarAtendimentoRequest request, @RequestHeader ("Authorization") String token) {
		atendimentoService.cadastrar(request, token);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}
	
	@GetMapping("/listar")	
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page, @RequestParam int id){		
		return ResponseEntity.status(HttpStatus.OK).body(atendimentoService.listarPorPagina(limit, page, id));
	} 
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<AtendimentoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(atendimentoService.buscarPorId(id));
	}
	
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarAtendimentoRequest request, @RequestHeader ("Authorization") String token){
		atendimentoService.atualizar(request, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();		
	}
	
	@PutMapping("alterar-status")
	public ResponseEntity<Void> alterarStatus(@RequestParam int id, @RequestParam int status, @RequestBody StatusRequest request,  @RequestHeader ("Authorization") String token) {
		atendimentoService.alterarStatus(id, status, request.getMotivo_cancelamento(), token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id, @RequestHeader ("Authorization") String token){
		atendimentoService.excluir(id, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
}
