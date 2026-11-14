package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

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

class LoginControllerTest {

	private LoginService loginService;
	private JwtUtils jwtUtils;
	private AuthCookieUtils authCookieUtils;
	private LoginController controller;

	@BeforeEach
	void setUp() {
		loginService = mock(LoginService.class);
		jwtUtils = mock(JwtUtils.class);
		authCookieUtils = mock(AuthCookieUtils.class);
		controller = new LoginController(loginService, jwtUtils, authCookieUtils);
	}

	@Test
	void deveValidarLoginGerarRefreshECriarCookies() {
		LoginRequest request = new LoginRequest("maria", "123");
		LoginResponse loginResponse = new LoginResponse(HttpStatus.OK, "access-token", "ADMIN", "10m", "Maria");
		HttpServletResponse response = mock(HttpServletResponse.class);

		when(loginService.validarLogin(request)).thenReturn(loginResponse);
		when(jwtUtils.generateRefreshToken("Maria", "maria", "ADMIN")).thenReturn("refresh-token");

		var result = controller.validarLogin(request, response);

		assertEquals(HttpStatus.OK, result.getStatusCode());
		assertNull(result.getBody().getToken());
		verify(authCookieUtils).writeAuthCookies(response, "access-token", "refresh-token");
	}

	@Test
	void deveRenovarTokenUsandoRefreshAtual() throws Exception {
		HttpServletRequest request = mock(HttpServletRequest.class);
		HttpServletResponse response = mock(HttpServletResponse.class);
		LoginResponse loginResponse = new LoginResponse(HttpStatus.OK, "novo-access", "DEV", "10m", "Joao");

		when(jwtUtils.resolveRefreshToken(request)).thenReturn("refresh-atual");
		when(loginService.atualizarToken("refresh-atual")).thenReturn(loginResponse);
		when(jwtUtils.getLoginFromToken("refresh-atual")).thenReturn("joao");
		when(jwtUtils.generateRefreshToken("Joao", "joao", "DEV")).thenReturn("novo-refresh");

		var result = controller.refresh(request, response);

		assertEquals(HttpStatus.OK, result.getStatusCode());
		assertNull(result.getBody().getToken());
		verify(authCookieUtils).writeAuthCookies(response, "novo-access", "novo-refresh");
	}

	@Test
	void deveDelegarOperacoesRestantesAoServico() {
		HttpServletResponse response = mock(HttpServletResponse.class);
		HttpServletRequest request = mock(HttpServletRequest.class);
		CadastroLoginRequest cadastro = new CadastroLoginRequest();
		AtualizarLoginRequest atualizacao = new AtualizarLoginRequest();
		ExecutorResponse executor = ExecutorResponse.builder().id(1).nome("Maria").build();
		LoginAtualizacaoResponse byId = new LoginAtualizacaoResponse();

		when(jwtUtils.resolveToken(request)).thenReturn("access");
		when(loginService.validarToken("access")).thenReturn(true);
		when(loginService.buscarPorToken()).thenReturn(executor);
		when(loginService.listarPorPagina(10, 2)).thenReturn(Map.of("data", List.of()));
		when(loginService.listarTodos()).thenReturn(List.of(executor));
		when(loginService.buscarPorId(9)).thenReturn(byId);
		when(loginService.buscarPorNome("Maria")).thenReturn(List.of(executor));
		when(loginService.retornarPerfil()).thenReturn(Map.of("role", "ADMIN"));

		assertEquals(HttpStatus.NO_CONTENT, controller.logout(response).getStatusCode());
		assertEquals(true, controller.validarToken(request).getBody());
		assertEquals(executor, controller.buscarPorToken().getBody());
		assertEquals(HttpStatus.CREATED, controller.cadastrarLogin(cadastro).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarPorPagina(10, 2).getStatusCode());
		assertEquals(1, controller.listarPorPagina().getBody().size());
		assertEquals(byId, controller.buscarPorId(9).getBody());
		assertEquals(1, controller.buscarPorId("Maria").getBody().size());
		assertEquals(HttpStatus.NO_CONTENT, controller.atualizar(atualizacao).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.excluirPorId(5).getStatusCode());
		assertEquals("ADMIN", controller.retornarPapeis().getBody().get("role"));

		verify(authCookieUtils).clearAuthCookies(response);
		verify(loginService).cadastrar(cadastro);
		verify(loginService).atualizar(atualizacao);
		verify(loginService).excluir(5);
	}
}
