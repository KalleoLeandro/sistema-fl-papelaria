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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;

@ExtendWith(MockitoExtension.class)
class AtendimentoRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private AtendimentoRepository repository;

	@BeforeEach
	void setUp() {
		repository = new AtendimentoRepository(namedParameterJdbcTemplate);
	}

	@Test
	void deveCadastrarAtendimentoERetornarIdGerado() {
		CadastrarAtendimentoRequest request = criarCadastroRequest();

		doAnswer(invocation -> {
			KeyHolder keyHolder = invocation.getArgument(2);
			keyHolder.getKeyList().add(Map.of("id", 11));
			return 1;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class), any(KeyHolder.class),
				any(String[].class));

		int id = repository.cadastrarAtendimento(request);

		assertEquals(11, id);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarAtendimentosPorPagina() throws Exception {
		doAnswer(invocation -> {
			RowMapper<AtendimentoResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockAtendimentoResumoResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(eq("SELECT COUNT(id_empresa) FROM atendimentos WHERE id_empresa = :id_empresa"),
				any(MapSqlParameterSource.class), eq(Integer.class))).thenReturn(3);

		Map<String, Object> result = repository.listarPorPagina(10, 1, 7);

		assertEquals(3, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarAtendimentoPorIdComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<AtendimentoResponse> rowMapper = invocation.getArgument(2);
			return rowMapper.mapRow(mockAtendimentoDetalheResultSet(), 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		AtendimentoResponse result = repository.buscarPorId(1);

		assertNotNull(result);
		assertEquals(1, result.getId());
		assertEquals("Joao", result.getSolicitante());
		assertEquals("REMOTO", result.getTipo_atendimento());
	}

	@Test
	void deveAtualizarAlterarStatusEExcluirAtendimento() {
		AtualizarAtendimentoRequest request = criarAtualizacaoRequest();

		repository.atualizar(request);
		repository.alterarStatus(1, 3, "ok", "Status atualizado");
		repository.excluir(1);

		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE atendimentos set id_empresa = :id_empresa, data_inicio = :data_inicio, data_fim = :data_fim, solicitante = :solicitante, tipo_atendimento = :tipo_atendimento, executores = :executores, valor_servico = :valor_servico, descricao = :descricao, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE atendimentos set status_atendimento = :status_atendimento,  motivo_cancelamento = :motivo_cancelamento, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("DELETE FROM atendimentos WHERE id = :id"),
				any(MapSqlParameterSource.class));
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveLancarNoContentQuandoAtendimentoNaoEncontrado() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(EmptyResultDataAccessException.class);

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.buscarPorId(81));

		assertEquals("Nenhum histórico encontrado.", ex.getMessage());
		assertEquals(HttpStatus.NO_CONTENT, ex.getStatus());
	}

	@Test
	void deveLancarErroQuandoAtualizacaoFalhar() {
		doThrow(new DataAccessException("falha") {
			private static final long serialVersionUID = 1L;
		}).when(namedParameterJdbcTemplate).update(eq(
				"UPDATE atendimentos set id_empresa = :id_empresa, data_inicio = :data_inicio, data_fim = :data_fim, solicitante = :solicitante, tipo_atendimento = :tipo_atendimento, executores = :executores, valor_servico = :valor_servico, descricao = :descricao, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));

		DefaultErrorException ex = assertThrows(DefaultErrorException.class,
				() -> repository.atualizar(criarAtualizacaoRequest()));

		assertEquals("Erro ao gravar os dados na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}

	private CadastrarAtendimentoRequest criarCadastroRequest() {
		return new CadastrarAtendimentoRequest(7, LocalDateTime.of(2026, 3, 21, 14, 0),
				LocalDateTime.of(2026, 3, 21, 15, 0), "Joao", "REMOTO", "Maria", 200.0, "Suporte", "Criado");
	}

	private AtualizarAtendimentoRequest criarAtualizacaoRequest() {
		return new AtualizarAtendimentoRequest(1, 7, LocalDateTime.of(2026, 3, 21, 14, 0),
				LocalDateTime.of(2026, 3, 21, 15, 0), "Joao", "REMOTO", "Maria", 200.0, "Suporte", "Atualizado", null);
	}

	private ResultSet mockAtendimentoResumoResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getInt("id")).thenReturn(1);
		when(rs.getInt("id_empresa")).thenReturn(7);
		when(rs.getTimestamp("data_inicio")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 14, 0)));
		when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 15, 0)));
		when(rs.getString("solicitante")).thenReturn("Joao");
		when(rs.getString("executores")).thenReturn("Maria");
		when(rs.getString("observacoes")).thenReturn("Criado");
		when(rs.getInt("status_atendimento")).thenReturn(2);
		return rs;
	}

	private ResultSet mockAtendimentoDetalheResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getInt("id")).thenReturn(1);
		when(rs.getInt("id_empresa")).thenReturn(7);
		when(rs.getTimestamp("data_inicio")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 14, 0)));
		when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 15, 0)));
		when(rs.getString("solicitante")).thenReturn("Joao");
		when(rs.getString("tipo_atendimento")).thenReturn("REMOTO");
		when(rs.getString("executores")).thenReturn("Maria");
		when(rs.getDouble("valor_servico")).thenReturn(200.0);
		when(rs.getString("descricao")).thenReturn("Suporte");
		when(rs.getString("observacoes")).thenReturn("Criado");
		when(rs.getInt("status_atendimento")).thenReturn(2);
		when(rs.getString("motivo_cancelamento")).thenReturn(null);
		return rs;
	}
}
