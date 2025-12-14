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

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.AvulsoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/avulso")
@RequiredArgsConstructor
public class AvulsoController {
	
	private final AvulsoService avulsoService;	
		
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarAvulsoRequest request, @RequestHeader ("Authorization") String token) {
		avulsoService.cadastrar(request, token);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}
	
	@GetMapping("/listar")	
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page){		
		return ResponseEntity.status(HttpStatus.OK).body(avulsoService.listarPorPagina(limit, page));
	}
	
	@GetMapping("/listar-com-pesquisa")	
	public ResponseEntity<Map<String, Object>> listarTodasPorAtributoEPagina(@RequestParam int limit, @RequestParam int page, @RequestParam String pesquisa){		
		return ResponseEntity.status(HttpStatus.OK).body(avulsoService.listarPorAtributoEPagina(limit, page, pesquisa));
	} 
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<AvulsoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(avulsoService.buscarPorId(id));
	}
	
	
	
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarAvulsoRequest request, @RequestHeader ("Authorization") String token){
		avulsoService.atualizar(request, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();		
	}
	
	@PutMapping("alterar-status")
	public ResponseEntity<Void> alterarStatus(@RequestParam int id, @RequestParam int status, @RequestBody StatusRequest request,  @RequestHeader ("Authorization") String token) {
		avulsoService.alterarStatus(id, status, request.getMotivo_cancelamento(), token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id, @RequestHeader ("Authorization") String token){
		avulsoService.excluir(id, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

}
