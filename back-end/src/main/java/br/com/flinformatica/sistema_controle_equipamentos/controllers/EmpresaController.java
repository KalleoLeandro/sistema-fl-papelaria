package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL')")
	public ResponseEntity<Void> cadastrar(@RequestBody CadastrarEmpresaRequest request, @RequestHeader("Authorization") String token){
		empresaService.cadastrar(request, token);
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
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL')")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarEmpresaRequest request, @RequestHeader("Authorization") String token){
		empresaService.atualizar(request, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<EmpresaResponse> buscarPorId(@PathVariable int id){		
		return ResponseEntity.status(HttpStatus.OK).body(empresaService.buscarPorId(id));
	}
	
	@DeleteMapping("/excluir/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL')")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id, @RequestHeader("Authorization") String token){		
		empresaService.excluir(id, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@PostMapping("salvar-infra/{id}") 
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL')")
	ResponseEntity<Void> salvarInfra(@RequestBody String texto, @PathVariable int id, @RequestHeader("Authorization") String token){		
		empresaService.salvarInfraestrutura(texto, id, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	} 

}
