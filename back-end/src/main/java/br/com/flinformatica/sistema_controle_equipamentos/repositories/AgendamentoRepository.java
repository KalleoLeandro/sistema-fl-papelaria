package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class AgendamentoRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private static final String COLUNAS = """
            id, titulo, tipo_tarefa, data_agendamento, detalhes, concluido, data_fim,
            fuso_horario, dia_inteiro, local_evento, cor_google, google_event_id,
            EXISTS(SELECT 1 FROM agenda_google_pendencias p
                WHERE p.google_event_id = agendamentos.google_event_id) AS sincronizacao_pendente
            """;

    final RowMapper<AgendamentoResponse> agendamentoMapper = (rs, rowNum) -> AgendamentoResponse.builder()
			.id(rs.getInt("id"))
			.titulo(rs.getString("titulo"))
			.tipo_tarefa(rs.getString("tipo_tarefa"))
			.data_agendamento(rs.getTimestamp("data_agendamento") != null ? rs.getTimestamp("data_agendamento").toLocalDateTime() : null)
			.data_fim(rs.getObject("data_fim", java.time.LocalDateTime.class))
            .fuso_horario(rs.getString("fuso_horario"))
            .dia_inteiro(rs.getBoolean("dia_inteiro"))
            .local_evento(rs.getString("local_evento"))
            .cor_google(rs.getString("cor_google"))
            .google_event_id(rs.getString("google_event_id"))
            .sincronizacao_pendente(rs.getBoolean("sincronizacao_pendente"))
            .detalhes(rs.getString("detalhes"))
			.concluido(rs.getBoolean("concluido"))
			.build();

	public int cadastrar(CadastrarAgendamentoRequest request, Integer idUsuarioCriacao) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = "INSERT INTO agendamentos(id_usuario_criacao, titulo, tipo_tarefa, data_agendamento, detalhes, concluido, data_fim, fuso_horario, dia_inteiro, local_evento, cor_google, google_event_id) "
				+ "VALUES(:id_usuario_criacao, :titulo, :tipo_tarefa, :data_agendamento, :detalhes, :concluido, :data_fim, :fuso, :dia_inteiro, :local, :cor, CONCAT('sce', REPLACE(UUID(), '-', '')))";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_usuario_criacao", idUsuarioCriacao)
				.addValue("titulo", request.getTitulo())
				.addValue("tipo_tarefa", request.getTipo_tarefa())
				.addValue("data_agendamento", request.getData_agendamento())
				.addValue("data_fim", request.getData_fim())
                .addValue("fuso", request.getFuso_horario())
                .addValue("dia_inteiro", request.getDia_inteiro())
                .addValue("local", request.getLocal_evento())
                .addValue("cor", request.getCor_google())
                .addValue("detalhes", request.getDetalhes())
				.addValue("concluido", request.isConcluido());
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados do agendamento na base.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Map<String, Object> listarPorPagina(Integer limit, Integer page) {
		String sqlList = "SELECT " + COLUNAS
				+ "FROM agendamentos ORDER BY data_agendamento DESC, id DESC LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit);

		try {
			List<AgendamentoResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, agendamentoMapper);
			String sqlCount = "SELECT COUNT(id) FROM agendamentos";
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, new MapSqlParameterSource(), Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);
			return resultado;
		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum agendamento encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar os agendamentos na base de dados.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public AgendamentoResponse buscarPorId(int id) {
		String sql = "SELECT " + COLUNAS + " FROM agendamentos WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);

		try {
			return namedParameterJdbcTemplate.queryForObject(sql, params, agendamentoMapper);
		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Agendamento nao encontrado.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar o agendamento na base de dados.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizar(AtualizarAgendamentoRequest request) {
		String sql = "UPDATE agendamentos SET titulo = :titulo, tipo_tarefa = :tipo_tarefa, "
				+ "data_agendamento = :data_agendamento, detalhes = :detalhes, concluido = :concluido, data_fim = :data_fim, fuso_horario = :fuso, dia_inteiro = :dia_inteiro, local_evento = :local, cor_google = :cor WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id", request.getId())
				.addValue("titulo", request.getTitulo())
				.addValue("tipo_tarefa", request.getTipo_tarefa())
				.addValue("data_agendamento", request.getData_agendamento())
				.addValue("data_fim", request.getData_fim())
                .addValue("fuso", request.getFuso_horario())
                .addValue("dia_inteiro", request.getDia_inteiro())
                .addValue("local", request.getLocal_evento())
                .addValue("cor", request.getCor_google())
                .addValue("detalhes", request.getDetalhes())
				.addValue("concluido", request.isConcluido());

		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao atualizar os dados do agendamento na base.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

    public AgendamentoResponse buscarPorEventoGoogle(String evento) {
        List<AgendamentoResponse> lista = namedParameterJdbcTemplate.query(
                "SELECT " + COLUNAS + " FROM agendamentos WHERE google_event_id = :evento",
                Map.of("evento", evento), agendamentoMapper);
        return lista.isEmpty() ? null : lista.getFirst();
    }

    public AgendamentoResponse bloquear(int id) {
        List<AgendamentoResponse> lista = namedParameterJdbcTemplate.query(
                "SELECT " + COLUNAS + " FROM agendamentos WHERE id = :id FOR UPDATE",
                Map.of("id", id), agendamentoMapper);
        if (lista.isEmpty()) {
            throw new DefaultErrorException("Agendamento nao encontrado.", HttpStatus.NOT_FOUND);
        }
        return lista.getFirst();
    }

	public void excluir(Integer id) {
		String sql = "DELETE FROM agendamentos WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);

		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao excluir o agendamento na base.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}

