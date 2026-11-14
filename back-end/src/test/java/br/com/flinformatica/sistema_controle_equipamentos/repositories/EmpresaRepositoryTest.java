package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import java.sql.Timestamp;
import java.time.LocalDateTime;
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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;

@ExtendWith(MockitoExtension.class)
class EmpresaRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private EmpresaRepository repository;

	@BeforeEach
	void setUp() {
		repository = new EmpresaRepository(namedParameterJdbcTemplate);
	}

	@Test
	void deveCadastrarEmpresaERetornarIdGerado() {
		CadastrarEmpresaRequest request = criarCadastroRequest();

		doAnswer(invocation -> {
			KeyHolder keyHolder = invocation.getArgument(2);
			keyHolder.getKeyList().add(Map.of("id", 9));
			return 1;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class), any(KeyHolder.class),
				any(String[].class));

		int id = repository.cadastrar(request, 3);

		assertEquals(9, id);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarEmpresasPorPagina() throws Exception {
		doAnswer(invocation -> {
			RowMapper<EmpresaResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockEmpresaResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(
				eq("SELECT (SELECT COUNT(id) FROM empresas) + (SELECT COUNT(id) FROM clientes)"),
				any(MapSqlParameterSource.class), eq(Integer.class))).thenReturn(3);

		Map<String, Object> result = repository.listarPorPagina(2, 1);

		assertEquals(3, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarEmpresaPorIdComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<EmpresaResponse> rowMapper = invocation.getArgument(2);
			return rowMapper.mapRow(mockEmpresaResultSet(), 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		EmpresaResponse result = repository.buscarPorId(1);

		assertNotNull(result);
		assertEquals(1, result.getId());
		assertEquals("Empresa Teste", result.getNome_fantasia());
		assertEquals("contato@empresa.com", result.getEmail());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarEmpresasPorPaginaENome() throws Exception {
		doAnswer(invocation -> {
			RowMapper<EmpresaResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockEmpresaResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
				.thenReturn(1);

		Map<String, Object> result = repository.listarPorPaginaENome(10, 1, "Empresa");

		assertEquals(1, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@Test
	void deveAtualizarSalvarInfraEstruturaEExcluirEmpresa() {
		AtualizarEmpresaRequest request = criarAtualizacaoRequest();

		repository.atualizar(request);
		repository.salvarInfraEstrutura("texto", 1);
		repository.excluir(1);

		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE empresas set nome_fantasia = :nome_fantasia, razao_social = :razao_social, cnpj = :cnpj, inscricao = :inscricao, possui_contrato = :possui_contrato, data_inicio = :data_inicio, data_fim = :data_fim,"
						+ " cep = :cep, endereco = :endereco, numero = :numero, complemento = :complemento, bairro = :bairro, cidade = :cidade, uf = :uf,"
						+ " telefone = :telefone, celular = :celular, email = :email, contato = :contato WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("UPDATE empresas set infraestrutura = :texto where id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("DELETE FROM empresas WHERE id = :id"),
				any(MapSqlParameterSource.class));
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveLancarNoContentQuandoEmpresaNaoEncontrada() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(EmptyResultDataAccessException.class);

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.buscarPorId(77));

		assertEquals("Nenhuma empresa encontrada.", ex.getMessage());
		assertEquals(HttpStatus.NO_CONTENT, ex.getStatus());
	}

	@Test
	void deveLancarErroQuandoExcluirFalhar() {
		doThrow(new DataAccessException("falha") {
			private static final long serialVersionUID = 1L;
		}).when(namedParameterJdbcTemplate).update(eq("DELETE FROM empresas WHERE id = :id"),
				any(MapSqlParameterSource.class));

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.excluir(4));

		assertEquals("Erro ao excluir o dado na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}

	private CadastrarEmpresaRequest criarCadastroRequest() {
		return new CadastrarEmpresaRequest("Empresa Teste", "Empresa Teste LTDA", "123", "999", true,
				LocalDateTime.of(2026, 3, 21, 10, 0), LocalDateTime.of(2026, 12, 21, 18, 0), "01001000",
				"Rua A", 123, "Sala 2", "Centro", "Sao Paulo", "SP", "1111-1111", "99999-9999",
				"contato@empresa.com", "Maria");
	}

	private AtualizarEmpresaRequest criarAtualizacaoRequest() {
		return new AtualizarEmpresaRequest(1, "Empresa Teste", "Empresa Teste LTDA", "123", "999", true,
				LocalDateTime.of(2026, 3, 21, 10, 0), LocalDateTime.of(2026, 12, 21, 18, 0), "01001000",
				"Rua A", 123, "Sala 2", "Centro", "Sao Paulo", "SP", "1111-1111", "99999-9999",
				"contato@empresa.com", "Maria");
	}

	private ResultSet mockEmpresaResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getInt("id")).thenReturn(1);
		when(rs.getString("nome_fantasia")).thenReturn("Empresa Teste");
		when(rs.getString("razao_social")).thenReturn("Empresa Teste LTDA");
		when(rs.getString("tipo_pessoa")).thenReturn("j");
		when(rs.getString("cnpj")).thenReturn("123");
		when(rs.getString("inscricao")).thenReturn("999");
		when(rs.getBoolean("possui_contrato")).thenReturn(true);
		when(rs.getTimestamp("data_inicio")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 10, 0)));
		when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 12, 21, 18, 0)));
		when(rs.getString("cep")).thenReturn("01001000");
		when(rs.getString("endereco")).thenReturn("Rua A");
		when(rs.getInt("numero")).thenReturn(123);
		when(rs.getString("complemento")).thenReturn("Sala 2");
		when(rs.getString("bairro")).thenReturn("Centro");
		when(rs.getString("cidade")).thenReturn("Sao Paulo");
		when(rs.getString("uf")).thenReturn("SP");
		when(rs.getString("telefone")).thenReturn("1111-1111");
		when(rs.getString("celular")).thenReturn("99999-9999");
		when(rs.getString("email")).thenReturn("contato@empresa.com");
		when(rs.getString("contato")).thenReturn("Maria");
		when(rs.getString("infraestrutura")).thenReturn("Rack e switches");
		return rs;
	}
}
