package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;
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

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.LoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.LoginService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/login")
@RequiredArgsConstructor
public class LoginController {
	
	private final LoginService loginService;

	@PostMapping("/validar-login")
	public ResponseEntity<LoginResponse> validarLogin(@RequestBody LoginRequest login) {		
		LoginResponse response = loginService.validarLogin(login);
		return ResponseEntity.status(response.getStatus()).body(response);
	}
	
	@PostMapping("/validar-token")
	public ResponseEntity<Boolean> validarToken(@RequestHeader("Authorization") String token) {		
		return ResponseEntity.ok(loginService.validarToken(token));
	}
	
	@GetMapping("/buscar-por-token")
	public ResponseEntity<ExecutorResponse> buscarPorToken(@RequestHeader("Authorization") String token) {		
		return ResponseEntity.ok(loginService.buscarPorToken(token));
	}
	
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrarLogin(@RequestBody CadastroLoginRequest request, @RequestHeader("Authorization") String token) {		
		loginService.cadastrar(request, token);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}	

	@GetMapping("/listar")
	public ResponseEntity<Map<String, Object>> listarPorPagina(@RequestParam Integer limit, @RequestParam Integer page) {		
		return ResponseEntity.status(HttpStatus.OK).body(loginService.listarPorPagina(limit, page));
	}
	
	@GetMapping("/listar-todos")
	public ResponseEntity<List<ExecutorResponse>> listarPorPagina() {		
		return ResponseEntity.status(HttpStatus.OK).body(loginService.listarTodos());
	}
	
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@GetMapping("/buscar-por-id/{id}")
	public ResponseEntity<LoginAtualizacaoResponse> buscarPorId(@PathVariable int id){
		return ResponseEntity.status(HttpStatus.OK).body(loginService.buscarPorId(id));
	}	
	
	@GetMapping("/buscar-por-nome")
	public ResponseEntity<List<ExecutorResponse>> buscarPorId(@RequestParam String nome){
		return ResponseEntity.status(HttpStatus.OK).body(loginService.buscarPorNome(nome));
	}
	
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarLoginRequest request, @RequestHeader("Authorization") String token){
		loginService.atualizar(request, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();		
	}
	
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id, @RequestHeader("Authorization") String token){
		loginService.excluir(id, token);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
	
	@GetMapping("/retorna-perfil")
	public ResponseEntity<Map<String, String>> retornarPapeis(@RequestHeader ("Authorization") String token) {
		return ResponseEntity.status(HttpStatus.OK).body(loginService.retornarPerfil(token));
	}
}
