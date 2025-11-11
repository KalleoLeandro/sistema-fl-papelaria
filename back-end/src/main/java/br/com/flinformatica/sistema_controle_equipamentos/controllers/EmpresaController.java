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

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.EmpresaService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/empresa")
@RequiredArgsConstructor
public class EmpresaController {
	
	private final EmpresaService empresaService;
	
	
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarEmpresaRequest request){
		empresaService.cadastrar(request);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}
	
	@GetMapping("/listar")
	public ResponseEntity<Map<String, Object>> listarTodasPorPagina(@RequestParam int limit, @RequestParam int page){		
		return ResponseEntity.status(HttpStatus.OK).body(empresaService.listarPorPagina(limit, page));
	}
	
	@GetMapping("/listar-por-nome")
	public ResponseEntity<Map<String, Object>> listarTodasPorPaginaENome(@RequestParam int limit, @RequestParam int page, @RequestParam String nome){		
		return ResponseEntity.status(HttpStatus.OK).body(empresaService.listarPorPaginaENome(limit, page, nome));
	}
	
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarEmpresaRequest request){
		empresaService.atualizar(request);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<EmpresaResponse> buscarPorId(@PathVariable int id){		
		return ResponseEntity.status(HttpStatus.OK).body(empresaService.buscarPorId(id));
	}
	
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id){		
		empresaService.excluir(id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@PostMapping("salvar-infra/{id}") 
	ResponseEntity<Void> salvarInfra(@RequestBody String texto, @PathVariable int id){		
		empresaService.salvarInfraestrutura(texto, id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	} 

}
