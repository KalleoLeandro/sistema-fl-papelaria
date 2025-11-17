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

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.EquipamentoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/equipamento")
@RequiredArgsConstructor
public class EquipamentoController {
	
	private final EquipamentoService equipamentoService;
	
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarEquipamentoRequest request, @RequestHeader("Authorization") String token){
		equipamentoService.cadastrar(request, token);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}
	
	@GetMapping("/listar")
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page, @RequestParam int id_empresa){		
		return ResponseEntity.status(HttpStatus.OK).body(equipamentoService.listarPorPagina(limit, page, id_empresa));
	}
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<EquipamentoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(equipamentoService.buscarPorId(id));
	}
	
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarEquipamentoRequest request, @RequestHeader("Authorization") String token){
		equipamentoService.atualizar(request, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();		
	}
	
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id, @RequestHeader("Authorization") String token){
		equipamentoService.excluir(id, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

}
