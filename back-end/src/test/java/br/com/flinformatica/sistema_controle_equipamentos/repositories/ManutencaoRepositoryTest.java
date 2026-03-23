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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;

@ExtendWith(MockitoExtension.class)
class ManutencaoRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private ManutencaoRepository repository;

	@BeforeEach
	void setUp() {
		repository = new ManutencaoRepository(namedParameterJdbcTemplate);
	}

	@Test
	void deveCadastrarManutencaoERetornarIdGerado() {
		CadastrarManutencaoRequest request = criarCadastroRequest();

		doAnswer(invocation -> {
			KeyHolder keyHolder = invocation.getArgument(2);
			keyHolder.getKeyList().add(Map.of("id", 12));
			return 1;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class), any(KeyHolder.class),
				any(String[].class));

		int id = repository.cadastrar(request);

		assertEquals(12, id);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarManutencoesPorPagina() throws Exception {
		doAnswer(invocation -> {
			RowMapper<ManutencaoResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockManutencaoResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(eq("SELECT COUNT(id_equipamento) FROM manutencao WHERE id_equipamento = :id_equipamento"),
				any(MapSqlParameterSource.class), eq(Integer.class))).thenReturn(2);

		Map<String, Object> result = repository.listarPorPagina(10, 1, 3);

		assertEquals(2, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarManutencaoPorIdComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<ManutencaoResponse> rowMapper = invocation.getArgument(2);
			return rowMapper.mapRow(mockManutencaoResultSet(), 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		ManutencaoResponse result = repository.buscarPorId(1);

		assertNotNull(result);
		assertEquals(1, result.getId());
		assertEquals("Preventiva", result.getTipo_servico());
		assertEquals("Maria", result.getExecutores());
	}

	@Test
	void deveAtualizarAlterarStatusEExcluirManutencao() {
		AtualizarManutencaoRequest request = criarAtualizacaoRequest();

		repository.atualizar(request);
		repository.alterarStatus(1, 3, "concluido", "Status atualizado");
		repository.excluir(1);

		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE manutencao set id_equipamento = :id_equipamento, data_inicio = :data_inicio, data_fim = :data_fim, tipo_atendimento = :tipo_atendimento, tipo_servico = :tipo_servico, valor_servico = :valor_servico, descricao = :descricao, observacoes = :observacoes, executores = :executores WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE manutencao set status_atendimento = :status_atendimento,  motivo_cancelamento = :motivo_cancelamento, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("DELETE FROM manutencao WHERE id = :id"),
				any(MapSqlParameterSource.class));
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveLancarNoContentQuandoManutencaoNaoEncontrada() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(EmptyResultDataAccessException.class);

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.buscarPorId(77));

		assertEquals("Nenhum histórico encontrado.", ex.getMessage());
		assertEquals(HttpStatus.NO_CONTENT, ex.getStatus());
	}

	@Test
	void deveLancarErroQuandoAlterarStatusFalhar() {
		doThrow(new DataAccessException("falha") {
			private static final long serialVersionUID = 1L;
		}).when(namedParameterJdbcTemplate).update(eq(
				"UPDATE manutencao set status_atendimento = :status_atendimento,  motivo_cancelamento = :motivo_cancelamento, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));

		DefaultErrorException ex = assertThrows(DefaultErrorException.class,
				() -> repository.alterarStatus(1, 4, "cancelado", "Status atualizado"));

		assertEquals("Erro ao gravar os dados na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}

	private CadastrarManutencaoRequest criarCadastroRequest() {
		return new CadastrarManutencaoRequest(3, LocalDateTime.of(2026, 3, 21, 10, 0),
				LocalDateTime.of(2026, 3, 21, 12, 0), "PRESENCIAL", "Preventiva", 150.0, "Troca de pasta", "Maria", "Criado");
	}

	private AtualizarManutencaoRequest criarAtualizacaoRequest() {
		return new AtualizarManutencaoRequest(1, 3, LocalDateTime.of(2026, 3, 21, 10, 0),
				LocalDateTime.of(2026, 3, 21, 12, 0), "PRESENCIAL", "Preventiva", 150.0, "Troca de pasta", "Maria", "Atualizado", null);
	}

	private ResultSet mockManutencaoResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getInt("id")).thenReturn(1);
		when(rs.getInt("id_equipamento")).thenReturn(3);
		when(rs.getTimestamp("data_inicio")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 10, 0)));
		when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 12, 0)));
		when(rs.getString("tipo_atendimento")).thenReturn("PRESENCIAL");
		when(rs.getString("tipo_servico")).thenReturn("Preventiva");
		when(rs.getDouble("valor_servico")).thenReturn(150.0);
		when(rs.getString("descricao")).thenReturn("Troca de pasta");
		when(rs.getString("observacoes")).thenReturn("Criado");
		when(rs.getString("executores")).thenReturn("Maria");
		when(rs.getInt("status_atendimento")).thenReturn(2);
		when(rs.getString("motivo_cancelamento")).thenReturn(null);
		return rs;
	}
}
