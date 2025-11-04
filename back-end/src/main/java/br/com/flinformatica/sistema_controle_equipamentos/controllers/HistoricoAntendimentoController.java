package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoAtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.HistoricoAtendimentoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/historico-atendimento")
@RequiredArgsConstructor
public class HistoricoAntendimentoController {
	
	private final HistoricoAtendimentoService atendimentoService;
	
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarHistoricoAtendimento request) {
		atendimentoService.cadastrar(request);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}
	
	@GetMapping("/listar")	
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page, @RequestParam int id){		
		return ResponseEntity.status(HttpStatus.OK).body(atendimentoService.listarPorPagina(limit, page, id));
	} 
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<HistoricoAtendimentoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(atendimentoService.buscarPorId(id));
	}
}
