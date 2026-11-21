package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;

@ExtendWith(MockitoExtension.class)
class DashboardRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private DashboardRepository repository;

	@BeforeEach
	void setUp() {
		repository = new DashboardRepository(namedParameterJdbcTemplate);
	}

	@Test
	void deveRetornarIndicadoresNumericos() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Double.class)))
				.thenReturn(123.45, 987.65);
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
				.thenReturn(2, 5, 7, 3, 4);

		assertEquals(123.45, repository.retornarLucrosDoMes());
		assertEquals(987.65, repository.retornarLucrosDoAno());
		assertEquals(2, repository.retornarContratosAcabando());
		assertEquals(5, repository.retornarTotalCancelados());
		assertEquals(7, repository.retornarTotalChamadosMesPorExecutor("Maria"));
		assertEquals(3, repository.retornarTotalChamadosAtrasadosPorExecutor("Maria"));
		assertEquals(4, repository.retornarTotalChamadosFinalizadosPorExecutor("Maria"));
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveRetornarLucrosEAggregadosMapeados() throws Exception {
		doAnswer(invocation -> {
			RowMapper<LucroDTO> rowMapper = invocation.getArgument(1);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getString("mes")).thenReturn("janeiro");
			when(rs.getDouble("valor")).thenReturn(350.0);
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(RowMapper.class));

		doAnswer(invocation -> {
			RowMapper<TipoAtendimentoDTO> rowMapper = invocation.getArgument(1);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getString("tipo")).thenReturn("REMOTO");
			when(rs.getInt("quantidade")).thenReturn(8);
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(eq(
				"SELECT " +
			    "    TRIM(tipo_atendimento) AS tipo, " +
			    "    COUNT(*) AS quantidade " +
			    "FROM ( " +
			    "    SELECT tipo_atendimento FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM manutencao " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM ordens_servico " +
			    ") t " +
			    "WHERE UPPER(TRIM(tipo_atendimento)) IN ('REMOTO', 'PRESENCIAL') " +
			    "GROUP BY TRIM(tipo_atendimento) " +
			    "ORDER BY tipo"), any(RowMapper.class));

		doAnswer(invocation -> {
			RowMapper<LucroDTO> rowMapper = invocation.getArgument(2);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getString("mes")).thenReturn("fevereiro");
			when(rs.getDouble("valor")).thenReturn(9.0);
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		List<LucroDTO> totais = repository.retornarTotalPorMes();
		List<TipoAtendimentoDTO> tipos = repository.retornarQuantidadeAtendimentoPorTipo();
		List<LucroDTO> porExecutor = repository.retornarTotalChamadosPorMesPorExecutor("Maria");

		assertEquals(1, totais.size());
		assertEquals("janeiro", totais.get(0).getMes());
		assertEquals(350.0, totais.get(0).getValor());
		assertEquals(1, tipos.size());
		assertEquals("REMOTO", tipos.get(0).getTipo());
		assertEquals(8, tipos.get(0).getQuantidade());
		assertEquals(1, porExecutor.size());
		assertEquals("fevereiro", porExecutor.get(0).getMes());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveRetornarTiposContratoEAgenda() throws Exception {
		doAnswer(invocation -> {
			RowMapper<TipoAtendimentoDTO> rowMapper = invocation.getArgument(2);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getString("tipo")).thenReturn("PRESENCIAL");
			when(rs.getInt("quantidade")).thenReturn(4);
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		doAnswer(invocation -> {
			RowMapper<ContratoCalendarioDTO> rowMapper = invocation.getArgument(1);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getInt("id_empresa")).thenReturn(3);
			when(rs.getString("nome_fantasia")).thenReturn("Empresa X");
			when(rs.getString("razao_social")).thenReturn("Empresa X LTDA");
			when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 4, 30, 18, 0)));
			when(rs.getLong("dias_para_encerrar")).thenReturn(40L);
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(eq("""
				SELECT
					id AS id_empresa,
					nome_fantasia,
					razao_social,
					data_fim,
					TIMESTAMPDIFF(DAY, NOW(), data_fim) AS dias_para_encerrar
				FROM empresas
				WHERE data_fim IS NOT NULL
				ORDER BY data_fim ASC, nome_fantasia ASC
				"""), any(RowMapper.class));

		doAnswer(invocation -> {
			RowMapper<AgendaEventoDTO> rowMapper = invocation.getArgument(1);
			ResultSet rs = mock(ResultSet.class);
			when(rs.getString("tipo")).thenReturn("ATENDIMENTO");
			when(rs.getInt("referencia_id")).thenReturn(9);
			when(rs.getObject("empresa_id")).thenReturn(3);
			when(rs.getString("titulo")).thenReturn("Empresa X");
			when(rs.getString("subtitulo")).thenReturn("Atendimento - Joao");
			when(rs.getTimestamp("data_evento")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 25, 14, 0)));
			when(rs.getBoolean("concluido")).thenReturn(false);
			return List.of(rowMapper.mapRow(rs, 1));
		}).when(namedParameterJdbcTemplate).query(eq("""
				SELECT tipo, referencia_id, empresa_id, titulo, subtitulo, data_evento, concluido
				FROM (
					SELECT
						'FINALIZACAO_CONTRATO' AS tipo,
						e.id AS referencia_id,
						e.id AS empresa_id,
						e.nome_fantasia AS titulo,
						'Finalizacao de contrato' AS subtitulo,
						e.data_fim AS data_evento,
						CASE WHEN e.data_fim <= NOW() THEN TRUE ELSE FALSE END AS concluido
					FROM empresas e
					WHERE e.data_fim IS NOT NULL

					UNION ALL

					SELECT
						'ORDEM_SERVICO' AS tipo,
						a.id AS referencia_id,
						NULL AS empresa_id,
						COALESCE(c.nome, e.nome_fantasia) AS titulo,
						'Ordem de servico' AS subtitulo,
						a.data_inicio AS data_evento,
						CASE WHEN a.status_atendimento = 3 THEN TRUE ELSE FALSE END AS concluido
					FROM ordens_servico a
					LEFT JOIN clientes c ON c.id = a.id_cliente
					LEFT JOIN empresas e ON e.id = a.id_empresa
					WHERE a.data_inicio IS NOT NULL

					UNION ALL

					SELECT
						'AGENDAMENTO' AS tipo,
						ag.id AS referencia_id,
						NULL AS empresa_id,
						ag.titulo AS titulo,
						COALESCE(ag.tipo_tarefa, 'Agendamento') AS subtitulo,
						ag.data_agendamento AS data_evento,
						ag.concluido AS concluido
					FROM agendamentos ag
					WHERE ag.data_agendamento IS NOT NULL

					UNION ALL

					SELECT
						'ATENDIMENTO' AS tipo,
						at.id AS referencia_id,
						at.id_empresa AS empresa_id,
						e.nome_fantasia AS titulo,
						CONCAT('Atendimento - ', COALESCE(at.solicitante, 'Sem solicitante')) AS subtitulo,
						at.data_inicio AS data_evento,
						CASE WHEN at.status_atendimento = 3 THEN TRUE ELSE FALSE END AS concluido
					FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) at
					LEFT JOIN empresas e ON e.id = at.id_empresa
					WHERE at.data_inicio IS NOT NULL

					UNION ALL

					SELECT
						'MANUTENCAO' AS tipo,
						m.id AS referencia_id,
						e.id AS empresa_id,
						COALESCE(eq.nome_maquina, e.nome_fantasia, 'Equipamento') AS titulo,
						CONCAT('Manutencao - ', COALESCE(e.nome_fantasia, 'Sem empresa')) AS subtitulo,
						m.data_inicio AS data_evento,
						CASE WHEN m.status_atendimento = 3 THEN TRUE ELSE FALSE END AS concluido
					FROM manutencao m
					LEFT JOIN equipamentos eq ON eq.id = m.id_equipamento
					LEFT JOIN empresas e ON e.id = eq.id_empresa
					WHERE m.data_inicio IS NOT NULL
				) agenda
				ORDER BY data_evento ASC, titulo ASC
				"""), any(RowMapper.class));

		List<TipoAtendimentoDTO> tipos = repository.retornarQuantidadeAtendimentoPorTipoPorExecutor("Maria");
		List<ContratoCalendarioDTO> contratos = repository.retornarContratosCalendario();
		List<AgendaEventoDTO> agenda = repository.retornarAgendaEventos();

		assertEquals(1, tipos.size());
		assertEquals("PRESENCIAL", tipos.get(0).getTipo());
		assertEquals(1, contratos.size());
		assertEquals("Empresa X", contratos.get(0).getNomeFantasia());
		assertEquals(1, agenda.size());
		assertEquals("ATENDIMENTO", agenda.get(0).getTipo());
		assertNotNull(agenda.get(0).getDataEvento());
	}

	@Test
	void deveLancarErroQuandoIndicadorFalhar() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Double.class)))
				.thenThrow(new DataAccessException("falha") {
					private static final long serialVersionUID = 1L;
				});

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.retornarLucrosDoMes());

		assertEquals("Erro ao consultar a soma na base de dados.", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}
}
