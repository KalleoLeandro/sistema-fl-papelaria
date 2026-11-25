package br.com.flinformatica.sistema_controle_equipamentos.repositories;


import java.util.List;
import java.time.LocalDateTime;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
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

	final RowMapper<ContratoCalendarioDTO> contratoCalendarioMapper = (rs, rowNum) -> ContratoCalendarioDTO.builder()
			.idEmpresa(rs.getInt("id_empresa"))
			.nomeFantasia(rs.getString("nome_fantasia"))
			.razaoSocial(rs.getString("razao_social"))
			.dataFim(rs.getTimestamp("data_fim") != null ? rs.getTimestamp("data_fim").toLocalDateTime() : null)
			.diasParaEncerrar(rs.getLong("dias_para_encerrar"))
			.build();

	final RowMapper<AgendaEventoDTO> agendaEventoMapper = (rs, rowNum) -> AgendaEventoDTO.builder()
			.tipo(rs.getString("tipo"))
			.referenciaId(rs.getInt("referencia_id"))
			.empresaId((Integer) rs.getObject("empresa_id"))
			.titulo(rs.getString("titulo"))
			.subtitulo(rs.getString("subtitulo"))
			.dataEvento(rs.getTimestamp("data_evento") != null ? rs.getTimestamp("data_evento").toLocalDateTime() : null)
			.dataFim(rs.getObject("data_fim", LocalDateTime.class))
            .diaInteiro(rs.getObject("dia_inteiro", Boolean.class))
            .corGoogle(rs.getString("cor_google"))
            .concluido(rs.getBoolean("concluido"))
			.build();

	/**
	 * Executa o metodo buildExecutorPattern.
	 * @param executorNome valor do parametro executorNome.
	 * @return resultado da operacao.
	 */
	private String buildExecutorPattern(String executorNome) {
		return executorNome;
	}
	
	/**
	 * Executa o metodo retornarLucrosDoMes.
	 * @return resultado da operacao.
	 */
	public double retornarLucrosDoMes() {
		String sql =
			    "SELECT " +
				" (SELECT COALESCE(SUM(valor_servico),0) FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    	    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-%m-01') " +
			    	    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 MONTH), '%Y-%m-01')) + " +

				" (SELECT COALESCE(SUM(valor_servico),0) FROM ordens_servico " +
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
	
	/**
	 * Executa o metodo retornarLucrosDoAno.
	 * @return resultado da operacao.
	 */
	public double retornarLucrosDoAno() {
		String sql =
				"SELECT " +
				" (SELECT COALESCE(SUM(valor_servico),0) FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
					    "   WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
					    "   AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01')) + " +

					    " (SELECT COALESCE(SUM(valor_servico),0) FROM ordens_servico " +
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
	
	/**
	 * Executa o metodo retornarContratosAcabando.
	 * @return resultado da operacao.
	 */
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
	
	/**
	 * Executa o metodo retornarTotalCancelados.
	 * @return resultado da operacao.
	 */
	public int retornarTotalCancelados() {
		String sql =
			    "SELECT COUNT(*) AS total_cancelados " +
			    "FROM ( " +
			    "  SELECT id FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados WHERE status_atendimento = 4 " +
			    "  UNION ALL " +
			    "  SELECT id FROM manutencao WHERE status_atendimento = 4 " +
			    "  UNION ALL " +
			    "  SELECT id FROM ordens_servico WHERE status_atendimento = 4 " +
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

	/**
	 * Executa o metodo retornarTotalChamadosMesPorExecutor.
	 * @param executorNome valor do parametro executorNome.
	 * @return resultado da operacao.
	 */
	public int retornarTotalChamadosMesPorExecutor(String executorNome) {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM ( " +
			    "  SELECT data_inicio, executores FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    "  UNION ALL " +
			    "  SELECT data_inicio, executores FROM manutencao " +
			    "  UNION ALL " +
			    "  SELECT data_inicio, executores FROM ordens_servico " +
			    ") t " +
			    "WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-%m-01') " +
			    "AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 MONTH), '%Y-%m-01') " +
			    "AND JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL";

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

	/**
	 * Executa o metodo retornarTotalChamadosAtrasadosPorExecutor.
	 * @param executorNome valor do parametro executorNome.
	 * @return resultado da operacao.
	 */
	public int retornarTotalChamadosAtrasadosPorExecutor(String executorNome) {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM ( " +
			    "  SELECT data_fim, status_atendimento, executores, NOW() AS referencia FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    "  UNION ALL " +
			    "  SELECT data_fim, status_atendimento, executores, NOW() FROM manutencao " +
			    "  UNION ALL " +
			    "  SELECT CASE WHEN status_atendimento = 5 THEN prazo_previsto ELSE COALESCE(prazo_previsto, data_fim) END, status_atendimento, executores, os_horario_local() FROM ordens_servico WHERE status_atendimento <> 6 " +
			    ") t " +
			    "WHERE data_fim < referencia " +
			    "AND status_atendimento NOT IN (3, 4) " +
			    "AND JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL";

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

	/**
	 * Executa o metodo retornarTotalChamadosFinalizadosPorExecutor.
	 * @param executorNome valor do parametro executorNome.
	 * @return resultado da operacao.
	 */
	public int retornarTotalChamadosFinalizadosPorExecutor(String executorNome) {
		String sql =
			    "SELECT COUNT(*) AS total " +
			    "FROM ( " +
			    "  SELECT status_atendimento, executores FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    "  UNION ALL " +
			    "  SELECT status_atendimento, executores FROM manutencao " +
			    "  UNION ALL " +
			    "  SELECT status_atendimento, executores FROM ordens_servico " +
			    ") t " +
			    "WHERE status_atendimento = 3 " +
			    "AND JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL";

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
	
	/**
	 * Executa o metodo retornarTotalPorMes.
	 * @return resultado da operacao.
	 */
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
			    "    SELECT MONTH(data_fim) AS mes_num, valor_servico FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    "    WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_fim) AS mes_num, valor_servico FROM manutencao " +
			    "    WHERE data_fim >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_fim < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_fim) AS mes_num, valor_servico FROM ordens_servico " +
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
	
	/**
	 * Executa o metodo retornarQuantidadeAtendimentoPorTipo.
	 * @return resultado da operacao.
	 */
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentoPorTipo() {
		String sql =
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
			    "ORDER BY tipo";
		
		try {
			List<TipoAtendimentoDTO> lista = namedParameterJdbcTemplate.query(sql,tipoAtendimentoMapper);
			return lista;
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo retornarTotalVendasPorMes.
	 * @return resultado da operacao.
	 */
	public List<LucroDTO> retornarTotalVendasPorMes() {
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
			    "    SUM(total_geral) AS valor " +
			    "FROM ( " +
			    "    SELECT MONTH(data_venda) AS mes_num, total_geral " +
			    "    FROM vendas " +
			    "    WHERE status='FINALIZADA' AND data_venda >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_venda < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    ") t " +
			    "GROUP BY mes_num " +
			    "ORDER BY mes_num";

		try {
			return namedParameterJdbcTemplate.query(sql, lucroMapper);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar as vendas por mes na base.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo retornarTotalChamadosPorMesPorExecutor.
	 * @param executorNome valor do parametro executorNome.
	 * @return resultado da operacao.
	 */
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
			    "    SELECT MONTH(data_inicio) AS mes_num FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados " +
			    "    WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    "      AND JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_inicio) AS mes_num FROM manutencao " +
			    "    WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    "      AND JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL " +

			    "    UNION ALL " +

			    "    SELECT MONTH(data_inicio) AS mes_num FROM ordens_servico " +
			    "    WHERE data_inicio >= DATE_FORMAT(NOW(), '%Y-01-01') " +
			    "      AND data_inicio < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 YEAR), '%Y-01-01') " +
			    "      AND JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL " +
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

	/**
	 * Executa o metodo retornarQuantidadeAtendimentoPorTipoPorExecutor.
	 * @param executorNome valor do parametro executorNome.
	 * @return resultado da operacao.
	 */
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentoPorTipoPorExecutor(String executorNome) {
		String sql =
			    "SELECT " +
			    "    TRIM(tipo_atendimento) AS tipo, " +
			    "    COUNT(*) AS quantidade " +
			    "FROM ( " +
			    "    SELECT tipo_atendimento FROM (SELECT base.* FROM chamados base WHERE NOT EXISTS (SELECT 1 FROM ordens_servico os WHERE os.id_chamado=base.id)) chamados WHERE JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM manutencao WHERE JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL " +
			    "    UNION ALL " +
			    "    SELECT tipo_atendimento FROM ordens_servico WHERE JSON_SEARCH(IF(JSON_VALID(executores), executores, JSON_ARRAY()), 'one', :executor, NULL, '$[*].nome') IS NOT NULL " +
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

	/**
	 * Executa o metodo retornarContratosCalendario.
	 * @return resultado da operacao.
	 */
	public List<ContratoCalendarioDTO> retornarContratosCalendario() {
		String sql = """
				SELECT
					id AS id_empresa,
					nome_fantasia,
					razao_social,
					data_fim,
					TIMESTAMPDIFF(DAY, NOW(), data_fim) AS dias_para_encerrar
				FROM empresas
				WHERE data_fim IS NOT NULL
				ORDER BY data_fim ASC, nome_fantasia ASC
				""";

		try {
			return namedParameterJdbcTemplate.query(sql, contratoCalendarioMapper);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar os contratos na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo retornarAgendaEventos.
	 * @return resultado da operacao.
	 */
	public List<AgendaEventoDTO> retornarAgendaEventos() {
		String sql = """
				SELECT agenda.*, CASE WHEN os.id IS NOT NULL THEN
                           DATE_ADD(DATE(GREATEST(os.data_inicio,
                               CASE WHEN os.status_atendimento IN (3,6) THEN COALESCE(os.data_fim, os.tma_finalizado_em, os.prazo_previsto)
                                    ELSE os.prazo_previsto END)), INTERVAL 1 DAY)
                           ELSE ag.data_fim END AS data_fim,
                       CASE WHEN os.id IS NOT NULL THEN TRUE ELSE ag.dia_inteiro END AS dia_inteiro, ag.cor_google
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
						CONCAT('OS #', a.id, COALESCE(CONCAT(' - ', NULLIF(a.titulo, '')), '')) AS titulo,
						'Ordem de servico' AS subtitulo,
						a.data_inicio AS data_evento,
						CASE WHEN a.status_atendimento IN (3,6) THEN TRUE ELSE FALSE END AS concluido
					FROM ordens_servico a
					LEFT JOIN clientes c ON c.id = a.id_cliente
					LEFT JOIN empresas e ON e.id = a.id_empresa
					WHERE a.data_inicio IS NOT NULL AND a.status_atendimento <> 4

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
                LEFT JOIN agendamentos ag ON agenda.tipo = 'AGENDAMENTO' AND ag.id = agenda.referencia_id
                LEFT JOIN ordens_servico os ON agenda.tipo = 'ORDEM_SERVICO' AND os.id = agenda.referencia_id
				ORDER BY data_evento ASC, titulo ASC
				""";

		try {
			return namedParameterJdbcTemplate.query(sql, agendaEventoMapper);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar os eventos da agenda na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}

