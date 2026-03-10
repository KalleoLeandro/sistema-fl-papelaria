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
import br.com.flinformatica.sistema_controle_equipamentos.utils.AuthCookieUtils;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/login")
@RequiredArgsConstructor
public class LoginController {

	private final LoginService loginService;
	private final JwtUtils jwtUtils;
	private final AuthCookieUtils authCookieUtils;

	@PostMapping("/validar-login")
	public ResponseEntity<LoginResponse> validarLogin(@RequestBody LoginRequest login, HttpServletResponse response) {
		LoginResponse loginResponse = loginService.validarLogin(login);
		String refreshToken = jwtUtils.generateRefreshToken(loginResponse.getUserName(), login.getLogin(),
				loginResponse.getPerfil());
		authCookieUtils.writeAuthCookies(response, loginResponse.getToken(), refreshToken);
		loginResponse.setToken(null);
		return ResponseEntity.status(loginResponse.getStatus()).body(loginResponse);
	}

	@PostMapping("/refresh")
	public ResponseEntity<LoginResponse> refresh(HttpServletRequest request, HttpServletResponse response) throws Exception {
		String refreshTokenAtual = jwtUtils.resolveRefreshToken(request);
		LoginResponse loginResponse = loginService.atualizarToken(refreshTokenAtual);
		String login = jwtUtils.getLoginFromToken(refreshTokenAtual);
		String novoRefreshToken = jwtUtils.generateRefreshToken(loginResponse.getUserName(), login,
				loginResponse.getPerfil());
		authCookieUtils.writeAuthCookies(response, loginResponse.getToken(), novoRefreshToken);
		loginResponse.setToken(null);
		return ResponseEntity.ok(loginResponse);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletResponse response) {
		authCookieUtils.clearAuthCookies(response);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/validar-token")
	public ResponseEntity<Boolean> validarToken(HttpServletRequest request) {
		return ResponseEntity.ok(loginService.validarToken(jwtUtils.resolveToken(request)));
	}

	@GetMapping("/buscar-por-token")
	public ResponseEntity<ExecutorResponse> buscarPorToken() {
		return ResponseEntity.ok(loginService.buscarPorToken());
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@PostMapping("/cadastrar")
	public ResponseEntity<Void> cadastrarLogin(@RequestBody CadastroLoginRequest request) {
		loginService.cadastrar(request);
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
	public ResponseEntity<LoginAtualizacaoResponse> buscarPorId(@PathVariable int id) {
		return ResponseEntity.status(HttpStatus.OK).body(loginService.buscarPorId(id));
	}

	@GetMapping("/buscar-por-nome")
	public ResponseEntity<List<ExecutorResponse>> buscarPorId(@RequestParam String nome) {
		return ResponseEntity.status(HttpStatus.OK).body(loginService.buscarPorNome(nome));
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@PutMapping("/atualizar")
	public ResponseEntity<Void> atualizar(@RequestBody AtualizarLoginRequest request) {
		loginService.atualizar(request);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
	@DeleteMapping("/excluir/{id}")
	public ResponseEntity<Void> excluirPorId(@PathVariable int id) {
		loginService.excluir(id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

	@GetMapping("/retorna-perfil")
	public ResponseEntity<Map<String, String>> retornarPapeis() {
		return ResponseEntity.status(HttpStatus.OK).body(loginService.retornarPerfil());
	}
}
