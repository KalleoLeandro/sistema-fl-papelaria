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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;

@ExtendWith(MockitoExtension.class)
class EquipamentoRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private EquipamentoRepository repository;

	@BeforeEach
	void setUp() {
		repository = new EquipamentoRepository(namedParameterJdbcTemplate);
	}

	@Test
	void deveCadastrarEquipamentoERetornarIdGerado() {
		CadastrarEquipamentoRequest request = criarCadastroRequest();

		doAnswer(invocation -> {
			KeyHolder keyHolder = invocation.getArgument(2);
			keyHolder.getKeyList().add(Map.of("id", 6));
			return 1;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class), any(KeyHolder.class),
				any(String[].class));

		int id = repository.cadastrar(request, 3);

		assertEquals(6, id);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarEquipamentosPorPagina() throws Exception {
		doAnswer(invocation -> {
			RowMapper<EquipamentoResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockEquipamentoResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(eq("SELECT COUNT(id) FROM equipamentos"),
				any(MapSqlParameterSource.class), eq(Integer.class))).thenReturn(4);

		Map<String, Object> result = repository.listarPorPagina(2, 1, 10);

		assertEquals(4, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarEquipamentoPorIdComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<EquipamentoResponse> rowMapper = invocation.getArgument(2);
			return rowMapper.mapRow(mockEquipamentoResultSet(), 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		EquipamentoResponse result = repository.buscarPorId(1);

		assertNotNull(result);
		assertEquals(1, result.getId());
		assertEquals("PC-01", result.getNome_maquina());
		assertEquals("Intel i5", result.getProcessador());
	}

	@Test
	void deveAtualizarEExcluirEquipamento() {
		AtualizarEquipamentoRequest request = criarAtualizacaoRequest();

		repository.atualizar(request);
		repository.excluir(1);

		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE equipamentos set id_empresa = :id_empresa, nome_maquina = :nome_maquina, setor = :setor, tipo_equipamento = :tipo_equipamento, "
						+ "placa_mae = :placa_mae, marca = :marca, modelo = :modelo, numero_serie = :numero_serie, processador = :processador, memoria = :memoria, hd_ssd = :hd_ssd, fonte = :fonte, "
						+ "gabinete = :gabinete, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("DELETE FROM equipamentos WHERE id = :id"),
				any(MapSqlParameterSource.class));
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveLancarNoContentQuandoEquipamentoNaoEncontrado() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(EmptyResultDataAccessException.class);

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.buscarPorId(99));

		assertEquals("Nenhum equipamento encontrado.", ex.getMessage());
		assertEquals(HttpStatus.NO_CONTENT, ex.getStatus());
	}

	@Test
	void deveLancarErroQuandoAtualizacaoFalhar() {
		doThrow(new DataAccessException("falha") {
			private static final long serialVersionUID = 1L;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class));

		DefaultErrorException ex = assertThrows(DefaultErrorException.class,
				() -> repository.atualizar(criarAtualizacaoRequest()));

		assertEquals("Erro ao gravar os dados na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}

	private CadastrarEquipamentoRequest criarCadastroRequest() {
		return new CadastrarEquipamentoRequest("PC-01", "Financeiro", "Desktop", "B660", "Dell", "Optiplex",
				"SN123", "Intel i5", "16GB", "512 SSD", "500W", "Mini Tower", 10, "Sem observacoes");
	}

	private AtualizarEquipamentoRequest criarAtualizacaoRequest() {
		return new AtualizarEquipamentoRequest(1, "PC-01", "Financeiro", "Desktop", "B660", "Dell", "Optiplex",
				"SN123", "Intel i5", "16GB", "512 SSD", "500W", "Mini Tower", 10, "Sem observacoes");
	}

	private ResultSet mockEquipamentoResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getInt("id")).thenReturn(1);
		when(rs.getString("nome_maquina")).thenReturn("PC-01");
		when(rs.getString("setor")).thenReturn("Financeiro");
		when(rs.getString("tipo_equipamento")).thenReturn("Desktop");
		when(rs.getString("placa_mae")).thenReturn("B660");
		when(rs.getString("marca")).thenReturn("Dell");
		when(rs.getString("modelo")).thenReturn("Optiplex");
		when(rs.getString("numero_serie")).thenReturn("SN123");
		when(rs.getString("processador")).thenReturn("Intel i5");
		when(rs.getString("memoria")).thenReturn("16GB");
		when(rs.getString("hd_ssd")).thenReturn("512 SSD");
		when(rs.getString("fonte")).thenReturn("500W");
		when(rs.getString("gabinete")).thenReturn("Mini Tower");
		when(rs.getInt("id_empresa")).thenReturn(10);
		when(rs.getString("observacoes")).thenReturn("Sem observacoes");
		return rs;
	}
}
