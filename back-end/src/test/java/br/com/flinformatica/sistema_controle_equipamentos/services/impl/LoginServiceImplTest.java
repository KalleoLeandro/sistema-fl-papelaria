package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.LoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;

class LoginServiceImplTest {

	private LoginRepository repository;
	private GeralUtils geralUtils;
	private JwtUtils jwtUtils;
	private LoginServiceImpl service;

	@BeforeEach
	void setUp() {
		repository = mock(LoginRepository.class);
		geralUtils = mock(GeralUtils.class);
		jwtUtils = mock(JwtUtils.class);
		service = new LoginServiceImpl(repository, geralUtils, jwtUtils);
	}

	@AfterEach
	void cleanUp() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void deveValidarLoginComSucesso() throws Exception {
		LoginRequest request = new LoginRequest("maria", "123");
		when(repository.buscarPorLoginESenha("maria", "123"))
				.thenReturn(LoginDTO.builder().nome("Maria").perfil("ADMIN").build());
		when(jwtUtils.generateAccessToken("Maria", "maria", "ADMIN")).thenReturn("token");
		when(jwtUtils.getExpirationDateFromToken("token")).thenReturn(new Date());
		when(geralUtils.converterData(org.mockito.ArgumentMatchers.any(Date.class))).thenReturn("21/03/2026");

		var response = service.validarLogin(request);

		assertEquals(HttpStatus.OK, response.getStatus());
		assertEquals("Maria", response.getUserName());
		assertEquals("ADMIN", response.getPerfil());
		assertEquals("token", response.getToken());
	}

	@Test
	void deveFalharQuandoCredenciaisForemInvalidasOuTokenNaoGerado() throws Exception {
		LoginRequest request = new LoginRequest("maria", "123");
		when(repository.buscarPorLoginESenha("maria", "123")).thenReturn(null);
		DefaultErrorException invalid = assertThrows(DefaultErrorException.class, () -> service.validarLogin(request));
		assertEquals(HttpStatus.UNAUTHORIZED, invalid.getStatus());

		when(repository.buscarPorLoginESenha("maria", "123"))
				.thenReturn(LoginDTO.builder().nome("Maria").perfil("ADMIN").build());
		when(jwtUtils.generateAccessToken("Maria", "maria", "ADMIN")).thenReturn("token");
		when(jwtUtils.getExpirationDateFromToken("token")).thenReturn(new Date());
		when(geralUtils.converterData(org.mockito.ArgumentMatchers.any(Date.class))).thenThrow(new RuntimeException("falha"));

		DefaultErrorException tokenError = assertThrows(DefaultErrorException.class, () -> service.validarLogin(request));
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, tokenError.getStatus());
	}

	@Test
	void deveAtualizarTokenOuRetornarErrosAdequados() throws Exception {
		when(jwtUtils.validateRefreshToken("refresh")).thenReturn(true);
		when(jwtUtils.getLoginFromToken("refresh")).thenReturn("maria");
		when(jwtUtils.getUsernameFromToken("refresh")).thenReturn("Maria");
		when(jwtUtils.getRolesFromToken("refresh")).thenReturn("ADMIN");
		when(jwtUtils.generateAccessToken("Maria", "maria", "ADMIN")).thenReturn("novo-token");
		when(jwtUtils.getExpirationDateFromToken("novo-token")).thenReturn(new Date());
		when(geralUtils.converterData(org.mockito.ArgumentMatchers.any(Date.class))).thenReturn("21/03/2026");

		var response = service.atualizarToken("refresh");
		assertEquals(HttpStatus.OK, response.getStatus());
		assertEquals("novo-token", response.getToken());

		DefaultErrorException invalid = assertThrows(DefaultErrorException.class, () -> service.atualizarToken(" "));
		assertEquals(HttpStatus.UNAUTHORIZED, invalid.getStatus());

		when(jwtUtils.validateRefreshToken("quebrado")).thenThrow(new RuntimeException("falha"));
		DefaultErrorException generic = assertThrows(DefaultErrorException.class, () -> service.atualizarToken("quebrado"));
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, generic.getStatus());
	}

	@Test
	void deveValidarTokenPeloJwtOuPelaAutenticacaoAtual() {
		when(jwtUtils.validateAccessToken("access")).thenReturn(true);
		assertEquals(true, service.validarToken("access"));

		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("maria", "x", List.of(() -> "ROLE_ADMIN")));
		assertEquals(true, service.validarToken(null));

		when(jwtUtils.validateAccessToken("boom")).thenThrow(new RuntimeException("erro"));
		DefaultErrorException exception = assertThrows(DefaultErrorException.class, () -> service.validarToken("boom"));
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getStatus());
	}

	@Test
	void deveDelegarOperacoesAdministrativas() {
		CadastroLoginRequest cadastro = new CadastroLoginRequest();cadastro.setPerfil("ADMIN");
		AtualizarLoginRequest atualizacao = new AtualizarLoginRequest();atualizacao.setPerfil("ADMIN");
		LoginAtualizacaoResponse byId = new LoginAtualizacaoResponse();
		ExecutorResponse executor = ExecutorResponse.builder().id(1).nome("Maria").build();
		when(repository.listarPorPagina(10, 1)).thenReturn(Map.of("lista", List.of()));
		when(repository.buscarPorId(2)).thenReturn(byId);
		when(repository.buscarPorNome("Maria")).thenReturn(List.of(executor));
		when(repository.listarTodos()).thenReturn(List.of(executor));

		service.cadastrar(cadastro);
		assertEquals(1, service.listarPorPagina(10, 1).size());
		assertEquals(byId, service.buscarPorId(2));
		assertEquals(1, service.buscarPorNome("Maria").size());
		service.atualizar(atualizacao);
		service.excluir(2);
		assertEquals(1, service.listarTodos().size());

		verify(repository).cadastrarLogin(cadastro);
		verify(repository).atualizar(atualizacao);
		verify(repository).excluir(2);
	}

	@Test
	void deveRetornarPerfilEExecutorPeloContextoAtual() {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("maria", "x", List.of(() -> "ROLE_DEV")));
		when(repository.buscarPorLogin("maria")).thenReturn(ExecutorResponse.builder().nome("Maria").build());

		assertEquals("DEV", service.retornarPerfil().get("role"));
		assertEquals("Maria", service.buscarPorToken().getNome());
	}

	@Test
	void deveTratarErrosAoRetornarPerfilOuExecutor() {
		SecurityContextHolder.clearContext();
		DefaultErrorException perfilError = assertThrows(DefaultErrorException.class, () -> service.retornarPerfil());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, perfilError.getStatus());

		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("maria", "x", List.of(() -> "ROLE_DEV")));
		when(repository.buscarPorLogin("maria")).thenThrow(new RuntimeException("erro"));
		DefaultErrorException executorError = assertThrows(DefaultErrorException.class, () -> service.buscarPorToken());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, executorError.getStatus());
	}
}
