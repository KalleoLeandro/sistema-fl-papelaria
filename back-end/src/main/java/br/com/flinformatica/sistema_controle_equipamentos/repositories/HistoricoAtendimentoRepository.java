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
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoAtendimentoResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class HistoricoAtendimentoRepository {
	
	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	
	final RowMapper<HistoricoAtendimentoResponse> historicoMapper = (rs, rowNum) ->
	HistoricoAtendimentoResponse.builder()
        .id(rs.getInt("id"))
        .id_empresa(rs.getInt("id_empresa"))
        .data_inicio(rs.getTimestamp("data_inicio") != null ? 
            rs.getTimestamp("data_inicio").toLocalDateTime() : null)
        .data_fim(rs.getTimestamp("data_fim") != null ? 
            rs.getTimestamp("data_fim").toLocalDateTime() : null)
        .solicitante(rs.getString("solicitante"))
        .executor(rs.getString("executor"))
        .descricao(rs.getString("descricao"))
        .build();

	public void cadastrarAtendimento(CadastrarHistoricoAtendimento request) {
		String sql = "INSERT INTO historico_atendimento (data_inicio, data_fim, solicitante, executor, descricao, id_empresa) values(:data_inicio, :data_fim, :solicitante, :executor, :descricao, :id_empresa)";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim())
				.addValue("solicitante", request.getSolicitante())
				.addValue("executor", request.getExecutor())
				.addValue("descricao", request.getDescricao())
				.addValue("id_empresa", request.getId_empresa());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public Map<String, Object> listarPorPagina(Integer limit, Integer page, int id) {
		String sqlList = "SELECT * FROM historico_atendimento WHERE id_empresa = :id_empresa ORDER BY data_inicio DESC LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_empresa", id)
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit);

		try {
			
			System.out.printf("SQL: %s%n", sqlList);
			System.out.printf("Params: id=%d, limit=%d, offset=%d%n", id, limit, (page - 1) * limit);
			
			List<HistoricoAtendimentoResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, historicoMapper);

			String sqlCount = "SELECT COUNT(id_empresa) FROM historico_atendimento WHERE id_empresa = :id_empresa";
			params = new MapSqlParameterSource()
					.addValue("id_empresa", id);
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, params, Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);

			return resultado;

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum histórico encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar o histórico de atendimentos na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public HistoricoAtendimentoResponse buscarPorId(int id) {
		String sql = "SELECT * FROM historico_atendimento WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			return namedParameterJdbcTemplate.<HistoricoAtendimentoResponse>queryForObject(sql, params, historicoMapper);

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum histórico encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar o histórico na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public void atualizar(AtualizarHistoricoAtendimento request) {
		String sql = "UPDATE historico_atendimento set id_empresa = :id_empresa, data_inicio = :data_inicio, data_fim = :data_fim, solicitante = :solicitante, executor = :executor, descricao = :descricao WHERE id = :id";
		
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id_empresa", request.getId_empresa())
				.addValue("id_empresa", request.getId_empresa())
				.addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim())
				.addValue("solicitante", request.getSolicitante())
				.addValue("executor", request.getExecutor())
				.addValue("descricao", request.getDescricao())							
				.addValue("id", request.getId());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public void excluir(Integer id) {
		String sql = "DELETE FROM historico_atendimento WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {		
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao excluir o dado na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}
