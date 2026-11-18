package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.KeyHolder;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginListaDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;

@ExtendWith(MockitoExtension.class)
class LoginRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private LoginRepository repository;

	@BeforeEach
	void setUp() {
		repository = new LoginRepository(namedParameterJdbcTemplate);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarPorLoginESenhaComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<LoginDTO> rowMapper = invocation.getArgument(2);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getString("nome")).thenReturn("Maria");
			when(rs.getString("login")).thenReturn("maria");
			when(rs.getString("senha")).thenReturn("123");
			when(rs.getString("perfil")).thenReturn("ADMIN");
			return rowMapper.mapRow(rs, 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		LoginDTO result = repository.buscarPorLoginESenha("maria", "123");

		assertNotNull(result);
		assertEquals("Maria", result.getNome());
		assertEquals("maria", result.getLogin());
		assertEquals("123", result.getSenha());
		assertEquals("ADMIN", result.getPerfil());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveRetornarNuloQuandoLoginESenhaNaoEncontrados() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(EmptyResultDataAccessException.class);

		LoginDTO result = repository.buscarPorLoginESenha("invalido", "x");

		assertNull(result);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveLancarErroQuandoBuscarPorLoginESenhaFalhar() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(new DataAccessException("falha") {
					private static final long serialVersionUID = 1L;
				});

		DefaultErrorException ex = assertThrows(DefaultErrorException.class,
				() -> repository.buscarPorLoginESenha("maria", "123"));

		assertEquals("Erro ao consultar os dados na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}

	@Test
	void deveCadastrarLoginERetornarIdGerado() {
		CadastroLoginRequest request = new CadastroLoginRequest("Maria", "maria", "123", "ADMIN");

		doAnswer(invocation -> {
			KeyHolder keyHolder = invocation.getArgument(2);
			keyHolder.getKeyList().add(Map.of("id", 15));
			return 1;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class), any(KeyHolder.class),
				any(String[].class));

		int id = repository.cadastrarLogin(request);

		assertEquals(15, id);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarLoginPorIdComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<LoginAtualizacaoResponse> rowMapper = invocation.getArgument(2);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getInt("id")).thenReturn(2);
			when(rs.getString("nome")).thenReturn("Maria");
			when(rs.getString("login")).thenReturn("maria");
			when(rs.getString("perfil")).thenReturn("ADMIN");
			return rowMapper.mapRow(rs, 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		LoginAtualizacaoResponse result = repository.buscarPorId(2);

		assertNotNull(result);
		assertEquals(2, result.getId());
		assertEquals("Maria", result.getNome());
		assertEquals("maria", result.getLogin());
		assertEquals("ADMIN", result.getPerfil());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarPaginaDeLogins() throws Exception {
		doAnswer(invocation -> {
			RowMapper<LoginListaDTO> rowMapper = invocation.getArgument(2);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getInt("id")).thenReturn(4);
			when(rs.getString("nome")).thenReturn("Maria");
			when(rs.getString("login")).thenReturn("maria");
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(eq("SELECT COUNT(id) FROM login"), any(MapSqlParameterSource.class),
				eq(Integer.class))).thenReturn(6);

		Map<String, Object> result = repository.listarPorPagina(2, 1);

		assertEquals(5, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarTodosExecutores() throws Exception {
		doAnswer(invocation -> {
			RowMapper<ExecutorResponse> rowMapper = invocation.getArgument(1);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getInt("id")).thenReturn(8);
			when(rs.getString("nome")).thenReturn("Maria");
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(RowMapper.class));

		List<ExecutorResponse> result = repository.listarTodos();

		assertEquals(1, result.size());
		assertEquals("Maria", result.get(0).getNome());
	}

	@Test
	void deveAtualizarEExcluirLogin() {
		AtualizarLoginRequest request = new AtualizarLoginRequest(2, "Maria", "maria", "123", "ADMIN");

		repository.atualizar(request);
		repository.excluir(2);

		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE login set nome = :nome, login = :login, senha = :senha, perfil = :perfil,id_empresa=:id_empresa WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("DELETE FROM login WHERE id = :id"),
				any(MapSqlParameterSource.class));
	}

	@Test
	void deveLancarErroQuandoExcluirFalhar() {
		doThrow(new DataAccessException("falha") {
			private static final long serialVersionUID = 1L;
		}).when(namedParameterJdbcTemplate).update(eq("DELETE FROM login WHERE id = :id"),
				any(MapSqlParameterSource.class));

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.excluir(3));

		assertEquals("Erro ao excluir o dado na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}
}
