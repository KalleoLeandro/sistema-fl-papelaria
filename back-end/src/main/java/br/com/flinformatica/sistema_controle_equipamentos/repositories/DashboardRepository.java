package br.com.flinformatica.sistema_controle_equipamentos.repositories;


import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class DashboardRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	
	final RowMapper<LucroDTO> lucroMapper = (rs, rowNum) -> LucroDTO.builder()
			.mes(rs.getString("mes"))
			.valor(rs.getDouble("valor"))
			.build();
	
	final RowMapper<TipoAtendimentoDTO> tipoAtendimentoMapper = (rs, rowNum) -> {
	    TipoAtendimentoDTO dto = new TipoAtendimentoDTO();
	    dto.setTipo(rs.getString("tipo"));
	    dto.setQuantidade(rs.getInt("quantidade"));
	    return dto;
	};

	private String buildExecutorPattern(String executorNome) {
		return "%\\\"nome\\\":\\\"" + executorNome + "\\\"%";
	}
	
	public double retornarLucrosDoMes() {
		String sql =
			    "SELECT " +
			    	    " (SELECT COALESCE(SUM(valor_servico),0) FROM atendimentos " +
			    	    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-%m-01') " +
			    	    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 MONTH), '%Y-%m-01')) + " +

			    	    " (SELECT COALESCE(SUM(valor_servico),0) FROM avulsos " +
			    	    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-%m-01') " +
			    	    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 MONTH), '%Y-%m-01')) + " +

			    	    " (SELECT COALESCE(SUM(valor_servico),0) FROM manutencao " +
			    	    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-%m-01') " +
			    	    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 MONTH), '%Y-%m-01')) " +
			    	    " AS total_geral";		

		try {
			Double valor = namedParameterJdbcTemplate.queryForObject(
					sql,
			        new MapSqlParameterSource(),
			        Double.class
			);
			
			return valor;

		}  catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public double retornarLucrosDoAno() {
		String sql =
				"SELECT " +
					    " (SELECT COALESCE(SUM(valor_servico),0) FROM atendimentos " +
					    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
					    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01')) + " +

					    " (SELECT COALESCE(SUM(valor_servico),0) FROM avulsos " +
					    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
					    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01')) + " +

					    " (SELECT COALESCE(SUM(valor_servico),0) FROM manutencao " +
					    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
					    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01')) " +
					    " AS total_geral";		

		try {
			Double valor = namedParameterJdbcTemplate.queryForObject(
					sql,
			        new MapSqlParameterSource(),
			        Double.class
			);
			
			return valor;

		}  catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public int retornarContratosAcabando() {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM empresas " +
			    "WHERE data_fim >= NOW() " +
			    "AND data_fim < DATE_ADD(NOW(), INTERVAL 30 DAY)";
		try {
			Integer valor = namedParameterJdbcTemplate.queryForObject(
					sql,
			        new MapSqlParameterSource(),
			        Integer.class
			);
			
			return valor;

		}  catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public int retornarTotalCancelados() {
		String sql =
			    "SELECT COUNT(*) AS total_cancelados " +
			    "FROM ( " +
			    "  SELECT id FROM atendimentos WHERE status_atendimento = 4 " +
			    "  UNION ALL " +
			    "  SELECT id FROM manutencao WHERE status_atendimento = 4 " +
			    "  UNION ALL " +
			    "  SELECT id FROM avulsos WHERE status_atendimento = 4 " +
			    ") t";
		
		try {
			Integer valor = namedParameterJdbcTemplate.queryForObject(
					sql,
			        new MapSqlParameterSource(),
			        Integer.class
			);
			
			return valor;

		}  catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int retornarTotalChamadosMesPorExecutor(String executorNome) {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM ( " +
			    "  SELECT data_inicio, executores FROM atendimentos " +
			    "  UNION ALL " +
			    "  SELECT data_inicio, executores FROM manutencao " +
			    "  UNION ALL " +
			    "  SELECT data_inicio, executores FROM avulsos " +
			    ") t " +
			    "WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-%m-01') " +
			    "AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 MONTH), '%Y-%m-01') " +
			    "AND executores LIKE :executor";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("executor", buildExecutorPattern(executorNome));

		try {
			Integer valor = namedParameterJdbcTemplate.queryForObject(sql, params, Integer.class);
			return valor;
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int retornarTotalChamadosAtrasadosPorExecutor(String executorNome) {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM ( " +
			    "  SELECT data_fim, status_atendimento, executores FROM atendimentos " +
			    "  UNION ALL " +
			    "  SELECT data_fim, status_atendimento, executores FROM manutencao " +
			    "  UNION ALL " +
			    "  SELECT data_fim, status_atendimento, executores FROM avulsos " +
			    ") t " +
			    "WHERE data_fim < NOW() " +
			    "AND status_atendimento NOT IN (3, 4) " +
			    "AND executores LIKE :executor";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("executor", buildExecutorPattern(executorNome));

		try {
			Integer valor = namedParameterJdbcTemplate.queryForObject(sql, params, Integer.class);
			return valor;
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int retornarTotalChamadosFinalizadosPorExecutor(String executorNome) {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM ( " +
			    "  SELECT status_atendimento, executores FROM atendimentos " +
			    "  UNION ALL " +
			    "  SELECT status_atendimento, executores FROM manutencao " +
			    "  UNION ALL " +
			    "  SELECT status_atendimento, executores FROM avulsos " +
			    ") t " +
			    "WHERE status_atendimento = 3 " +
			    "AND executores LIKE :executor";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("executor", buildExecutorPattern(executorNome));

		try {
			Integer valor = namedParameterJdbcTemplate.queryForObject(sql, params, Integer.class);
			return valor;
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar a soma na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public List<LucroDTO> retornarTotalPorMes(){
		String sql =
			    "SELECT " +
			    "    mes_num, " +
			    "    CASE mes_num " +
			    "        WHEN 1 THEN 'janeiro' " +
			    "        WHEN 2 THEN 'fevereiro' " +
			    "        WHEN 3 THEN 'março' " +
			    "        WHEN 4 THEN 'abril' " +
			    "        WHEN 5 THEN 'maio' " +
			    "        WHEN 6 THEN 'junho' " +
			    "        WHEN 7 THEN 'julho' " +
			    "        WHEN 8 THEN 'agosto' " +
			    "        WHEN 9 THEN 'setembro' " +
			    "        WHEN 10 THEN 'outubro' " +
			    "        WHEN 11 THEN 'novembro' " +
			    "        WHEN 12 THEN 'dezembro' " +
			    "    END AS mes, " +
			    "    SUM(valor_servico) AS valor " +
			    "FROM ( " +
			    "    SELECT MONTH(data_fim) AS mes_num, valor_servico FROM atendimentos " +
			    "    WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_fim) AS mes_num, valor_servico FROM manutencao " +
			    "    WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_fim) AS mes_num, valor_servico FROM avulsos " +
			    "    WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    ") t " +
			    "GROUP BY mes_num " +
			    "ORDER BY mes_num";
		
		try {
			List<LucroDTO> lista = namedParameterJdbcTemplate.query(sql,lucroMapper);
			return lista;
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentoPorTipo() {
		String sql =
			    "SELECT " +
			    "    TRIM(tipo_atendimento) AS tipo, " +
			    "    COUNT(*) AS quantidade " +
			    "FROM ( " +
			    "    SELECT tipo_atendimento FROM atendimentos " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM manutencao " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM avulsos " +
			    ") t " +
			    "WHERE UPPER(TRIM(tipo_atendimento)) IN ('REMOTO', 'PRESENCIAL') " +
			    "GROUP BY TRIM(tipo_atendimento) " +
			    "ORDER BY tipo";
		
		try {
			List<TipoAtendimentoDTO> lista = namedParameterJdbcTemplate.query(sql,tipoAtendimentoMapper);
			return lista;
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<LucroDTO> retornarTotalChamadosPorMesPorExecutor(String executorNome){
		String sql =
			    "SELECT " +
			    "    mes_num, " +
			    "    CASE mes_num " +
			    "        WHEN 1 THEN 'janeiro' " +
			    "        WHEN 2 THEN 'fevereiro' " +
			    "        WHEN 3 THEN 'março' " +
			    "        WHEN 4 THEN 'abril' " +
			    "        WHEN 5 THEN 'maio' " +
			    "        WHEN 6 THEN 'junho' " +
			    "        WHEN 7 THEN 'julho' " +
			    "        WHEN 8 THEN 'agosto' " +
			    "        WHEN 9 THEN 'setembro' " +
			    "        WHEN 10 THEN 'outubro' " +
			    "        WHEN 11 THEN 'novembro' " +
			    "        WHEN 12 THEN 'dezembro' " +
			    "    END AS mes, " +
			    "    COUNT(*) AS valor " +
			    "FROM ( " +
			    "    SELECT MONTH(data_inicio) AS mes_num FROM atendimentos " +
			    "    WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    "      AND executores LIKE :executor " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_inicio) AS mes_num FROM manutencao " +
			    "    WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    "      AND executores LIKE :executor " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_inicio) AS mes_num FROM avulsos " +
			    "    WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    "      AND executores LIKE :executor " +
			    ") t " +
			    "GROUP BY mes_num " +
			    "ORDER BY mes_num";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("executor", buildExecutorPattern(executorNome));

		try {
			return namedParameterJdbcTemplate.query(sql, params, lucroMapper);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentoPorTipoPorExecutor(String executorNome) {
		String sql =
			    "SELECT " +
			    "    TRIM(tipo_atendimento) AS tipo, " +
			    "    COUNT(*) AS quantidade " +
			    "FROM ( " +
			    "    SELECT tipo_atendimento FROM atendimentos WHERE executores LIKE :executor " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM manutencao WHERE executores LIKE :executor " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM avulsos WHERE executores LIKE :executor " +
			    ") t " +
			    "WHERE UPPER(TRIM(tipo_atendimento)) IN ('REMOTO', 'PRESENCIAL') " +
			    "GROUP BY TRIM(tipo_atendimento) " +
			    "ORDER BY tipo";

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("executor", buildExecutorPattern(executorNome));

		try {
			return namedParameterJdbcTemplate.query(sql, params, tipoAtendimentoMapper);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}
