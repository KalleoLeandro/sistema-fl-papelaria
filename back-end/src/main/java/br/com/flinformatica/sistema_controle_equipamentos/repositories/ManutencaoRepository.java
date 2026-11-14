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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ManutencaoRepository {
	
	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	
	final RowMapper<ManutencaoResponse> historicoMapper = (rs, rowNum) ->
    ManutencaoResponse.builder()
        .id(rs.getInt("id"))
        .id_equipamento(rs.getInt("id_equipamento"))
        .data_inicio(rs.getTimestamp("data_inicio") != null ? 
            rs.getTimestamp("data_inicio").toLocalDateTime() : null)
        .data_fim(rs.getTimestamp("data_fim") != null ? 
            rs.getTimestamp("data_fim").toLocalDateTime() : null)
        .tipo_atendimento(rs.getString("tipo_atendimento"))
        .tipo_servico(rs.getString("tipo_servico"))
        .descricao(rs.getString("descricao"))
        .observacoes(rs.getString("observacoes"))
        .executores(rs.getString("executores"))
        .status_atendimento(rs.getInt("status_atendimento"))
        .motivo_cancelamento(rs.getString("motivo_cancelamento"))
        .build();
    
    
	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 * @return resultado da operacao.
	 */
	public int cadastrar(CadastrarManutencaoRequest request, Integer idUsuarioCriacao) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = "INSERT INTO manutencao(id_usuario_criacao, data_inicio, data_fim, tipo_atendimento, status_atendimento, tipo_servico, descricao, observacoes, id_equipamento, executores) values(:id_usuario_criacao, :data_inicio, :data_fim, :tipo_atendimento, :status_atendimento, :tipo_servico, :descricao, :observacoes, :id_equipamento, :executores)";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_usuario_criacao", idUsuarioCriacao)
				.addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim())
				.addValue("tipo_atendimento", request.getTipo_atendimento())				
				.addValue("status_atendimento", statusInicial(request.getStatus_atendimento()))
				.addValue("tipo_servico", request.getTipo_servico())
				.addValue("descricao", request.getDescricao())
				.addValue("observacoes", request.getObservacoes())
				.addValue("id_equipamento", request.getId_equipamento())
				.addValue("executores", request.getExecutores());
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private int statusInicial(int status) {
		return status >= 1 && status <= 4 ? status : 1;
	}
	
    
	/**
	 * Executa o metodo listarPorPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> listarPorPagina(Integer limit, Integer page, int id) {
		String sqlList = "SELECT * FROM manutencao WHERE id_equipamento = :id_equipamento ORDER BY id DESC LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_equipamento", id)
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit);

		try {
			
			System.out.printf("SQL: %s%n", sqlList);
			System.out.printf("Params: id=%d, limit=%d, offset=%d%n", id, limit, (page - 1) * limit);
			
			List<ManutencaoResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, historicoMapper);

			String sqlCount = "SELECT COUNT(id_equipamento) FROM manutencao WHERE id_equipamento = :id_equipamento";
			params = new MapSqlParameterSource()
					.addValue("id_equipamento", id);
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, params, Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);

			return resultado;

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum hist\u00f3rico encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar o hist\u00f3rico do equipamento na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
    
	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	public ManutencaoResponse buscarPorId(int id) {
		String sql = "SELECT * FROM manutencao WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			return namedParameterJdbcTemplate.<ManutencaoResponse>queryForObject(sql, params, historicoMapper);

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum hist\u00f3rico encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar o hist\u00f3rico na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
    
	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	public void atualizar(AtualizarManutencaoRequest request) {
		String sql = "UPDATE manutencao set id_equipamento = :id_equipamento, data_inicio = :data_inicio, data_fim = :data_fim, tipo_atendimento = :tipo_atendimento, tipo_servico = :tipo_servico, descricao = :descricao, observacoes = :observacoes, executores = :executores WHERE id = :id";
		
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_equipamento", request.getId_equipamento())
				.addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim())
				.addValue("tipo_atendimento", request.getTipo_atendimento())
				.addValue("tipo_servico", request.getTipo_servico())	
				.addValue("descricao", request.getDescricao())
				.addValue("observacoes", request.getObservacoes())
				.addValue("executores", request.getExecutores())
				.addValue("id", request.getId());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
    
	/**
	 * Executa o metodo excluir.
	 * @param id valor do parametro id.
	 */
	public void excluir(Integer id) {
		String sql = "DELETE FROM manutencao WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {		
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao excluir o dado na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}


	/**
	 * Executa o metodo alterarStatus.
	 * @param id valor do parametro id.
	 * @param status valor do parametro status.
	 * @param motivo_cancelamento valor do parametro motivo_cancelamento.
	 */
	public void alterarStatus(int id, int status, String motivo_cancelamento, String observacoes) {
		String sql = "UPDATE manutencao set status_atendimento = :status_atendimento, "
				+ " motivo_cancelamento = :motivo_cancelamento, observacoes = :observacoes"
				+ " WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("status_atendimento", status)
				.addValue("motivo_cancelamento", motivo_cancelamento)
				.addValue("observacoes", observacoes)
				.addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
		
	}
    public void bloquear(int id) {
        namedParameterJdbcTemplate.queryForObject("SELECT id FROM manutencao WHERE id = :id FOR UPDATE", new MapSqlParameterSource("id", id), Integer.class);
    }
}

