package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.PagamentoResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class AvulsoRepository {
    static final String SQL_ORCAMENTO_PENDENTE = """
            SELECT EXISTS(SELECT 1 FROM orcamentos
              WHERE id_avulso=:id AND status NOT IN ('APROVADO','REJEITADO'))
            """;

    public boolean possuiOrcamentoPendente(int id) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
                SQL_ORCAMENTO_PENDENTE, new MapSqlParameterSource("id", id), Boolean.class));
    }

    public boolean possuiOrcamento(int id) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM orcamentos WHERE id_avulso=:id)",
                new MapSqlParameterSource("id", id), Boolean.class));
    }

    public boolean possuiRecebimentoHistorico(int id) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM avulso_pagamentos WHERE id_avulso=:id)
                    OR EXISTS(SELECT 1 FROM avulsos WHERE id=:id AND total>0
                       AND UPPER(TRIM(forma_pagamento)) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO'))
                """, new MapSqlParameterSource("id", id), Boolean.class));
    }

    static final String SQL_VENDA_FINALIZADA = """
            SELECT EXISTS(SELECT 1 FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento
              WHERE (v.id_avulso=:id OR o.id_avulso=:id) AND v.status='FINALIZADA')
            """;

    public boolean possuiVendaFinalizada(int id) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
                SQL_VENDA_FINALIZADA, new MapSqlParameterSource("id", id), Boolean.class));
    }

    public void registrarEstornoDaOs(int id) {
        namedParameterJdbcTemplate.update(
                "UPDATE avulsos SET recebimento_estornado_em=NOW() WHERE id=:id",
                new MapSqlParameterSource("id", id));
    }

    public void estornarVendasDaOs(int id, String motivo) {
        var params = new MapSqlParameterSource("id", id).addValue("motivo", motivo);
        var vendas = namedParameterJdbcTemplate.queryForList("""
                SELECT v.id FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento
                WHERE (v.id_avulso=:id OR o.id_avulso=:id) AND v.status='FINALIZADA'
                ORDER BY v.id FOR UPDATE
                """, params, Integer.class);
        if (vendas.isEmpty()) return;
        params.addValue("vendas", vendas);
        var pecas = namedParameterJdbcTemplate.queryForList("""
                SELECT i.id_produto, SUM(i.quantidade) AS quantidade
                FROM venda_itens i JOIN vendas v ON v.id=i.id_venda
                WHERE v.id IN (:vendas) AND v.estoque_baixado=TRUE
                  AND i.tipo_item='PRODUTO' AND i.id_produto IS NOT NULL
                GROUP BY i.id_produto ORDER BY i.id_produto
                """, params);
        for (var peca : pecas) {
            namedParameterJdbcTemplate.update("UPDATE produtos SET estoque_atual=estoque_atual+:quantidade WHERE id=:id_produto", peca);
        }
        namedParameterJdbcTemplate.update("""
                UPDATE vendas SET status='CANCELADA', cancelado_em=NOW(), motivo_cancelamento=:motivo,
                    estoque_baixado=IF(estoque_baixado IS NULL,NULL,FALSE)
                WHERE id IN (:vendas)
                """, params);
    }

    public boolean possuiVendaVinculada(int id) {
        Integer quantidade=namedParameterJdbcTemplate.queryForObject("SELECT COUNT(*) FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE v.id_avulso=:id OR o.id_avulso=:id",new MapSqlParameterSource("id",id),Integer.class);
        return quantidade!=null&&quantidade>0;
    }
    public void cancelarRascunhoDaOs(int id,String motivo) {
        var p=new MapSqlParameterSource("id",id).addValue("motivo",motivo);
        namedParameterJdbcTemplate.update("UPDATE vendas SET status='CANCELADA',cancelado_em=NOW(),motivo_cancelamento=:motivo WHERE id_avulso=:id AND status='RASCUNHO'",p);
    }

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	final RowMapper<AvulsoResponse> historicoMapperPorId = (rs, rowNum) -> AvulsoResponse.builder().id(rs.getInt("id")).prioridade(rs.getString("prioridade")).id_atendimento((Integer)rs.getObject("id_atendimento"))
			.nome_cliente(rs.getString("nome_cliente"))
			.cpf_cnpj(rs.getString("cpf_cnpj")).ie(rs.getString("ie"))
			.razao_social(rs.getString("razao_social"))
			.data_inicio(
					rs.getTimestamp("data_inicio") != null ? rs.getTimestamp("data_inicio").toLocalDateTime() : null)
			.data_fim(rs.getTimestamp("data_fim") != null ? rs.getTimestamp("data_fim").toLocalDateTime() : null)
			.id_empresa((Integer)rs.getObject("id_empresa")).tipo_pessoa(rs.getString("tipo_pessoa"))
			.tipo_atendimento(rs.getString("tipo_atendimento"))
			.executores(rs.getString("executores")).cep(rs.getString("cep")).endereco(rs.getString("endereco"))
			.numero(rs.getInt("numero")).complemento(rs.getString("complemento")).bairro(rs.getString("bairro"))
			.cidade(rs.getString("cidade")).uf(rs.getString("uf")).telefone(rs.getString("telefone"))
			.celular(rs.getString("celular")).email(rs.getString("email")).contato(rs.getString("contato"))
			.forma_pagamento(rs.getString("forma_pagamento"))
			.status_atendimento(rs.getInt("status_atendimento"))
			.motivo_cancelamento(rs.getString("motivo_cancelamento"))
			.descricao(rs.getString("descricao"))
			.observacoes(rs.getString("observacoes"))
			.deslocamento(rs.getInt("deslocamento"))
			.valor_deslocamento(rs.getDouble("valor_deslocamento"))
			.total(rs.getDouble("total"))
            .desconto_recebimento(rs.getBigDecimal("desconto_recebimento"))
            .observacoes_recebimento(rs.getString("observacoes_recebimento"))
			.pagamentos(List.of())
			.build();

	final RowMapper<AvulsoResponse> historicoMapper = (rs, rowNum) -> AvulsoResponse.builder().id(rs.getInt("id")).prioridade(rs.getString("prioridade")).id_atendimento((Integer)rs.getObject("id_atendimento"))
			.nome_cliente(rs.getString("nome_cliente"))
			.cpf_cnpj(rs.getString("cpf_cnpj"))
			.forma_pagamento(rs.getString("forma_pagamento"))
			.data_inicio(
					rs.getTimestamp("data_inicio") != null ? rs.getTimestamp("data_inicio").toLocalDateTime() : null)
			.data_fim(rs.getTimestamp("data_fim") != null ? rs.getTimestamp("data_fim").toLocalDateTime() : null)
			.executores(rs.getString("executores"))
			.status_atendimento(rs.getInt("status_atendimento"))
			.pagamentos(List.of())
			.build();

	final RowMapper<PagamentoResponse> pagamentoMapper = (rs, rowNum) -> PagamentoResponse.builder()
			.id(rs.getInt("id"))
			.codigo(rs.getString("codigo"))
			.id_venda(null)
			.data_pagamento(rs.getTimestamp("data_pagamento") != null ? rs.getTimestamp("data_pagamento").toLocalDateTime() : null)
			.forma_pagamento(rs.getString("forma_pagamento"))
			.valor_pago(rs.getBigDecimal("valor_pago"))
			.troco(rs.getBigDecimal("troco"))
			.observacoes(rs.getString("observacoes"))
			.criado_em(rs.getTimestamp("criado_em") != null ? rs.getTimestamp("criado_em").toLocalDateTime() : null)
			.build();

	public int cadastrar(CadastrarAvulsoRequest request, Integer idUsuarioCriacao, Integer idCliente, Integer idEmpresa) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = "INSERT INTO avulsos(id_usuario_criacao, id_cliente, id_empresa, data_inicio, data_fim, tipo_atendimento, status_atendimento, executores, descricao, "
				+ "forma_pagamento, deslocamento, valor_deslocamento, total, observacoes,prioridade) "
				+ "values(:id_usuario_criacao, :id_cliente, :id_empresa, :data_inicio, :data_fim, :tipo_atendimento, :status_atendimento, :executores, :descricao, "
				+ ":forma_pagamento, :deslocamento, :valor_deslocamento, :total, :observacoes,COALESCE(:prioridade,'MEDIA'))";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id_usuario_criacao", idUsuarioCriacao)
				.addValue("id_cliente", idCliente).addValue("id_empresa", idEmpresa)
				.addValue("data_inicio", request.getData_inicio()).addValue("data_fim", request.getData_fim())
				.addValue("tipo_atendimento", request.getTipo_atendimento())
				.addValue("status_atendimento", statusInicial(request.getStatus_atendimento()))
				.addValue("executores", request.getExecutores()).addValue("descricao", request.getDescricao())
				.addValue("forma_pagamento", request.getForma_pagamento())
				.addValue("deslocamento", request.getDeslocamento()).addValue("valor_deslocamento", request.getValor_deslocamento())
				.addValue("total", request.getTotal()).addValue("observacoes", request.getObservacoes()).addValue("prioridade",request.getPrioridade());
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int cadastrar(CadastrarAvulsoRequest request, Integer idUsuarioCriacao) {
		return cadastrar(request, idUsuarioCriacao, null, null);
	}

	public List<AvulsoResponse> listarQuadro() {
        String sql = """
            SELECT a.id, a.prioridade, a.id_atendimento, COALESCE(c.nome, e.nome_fantasia) AS nome_cliente,
                a.data_inicio, a.executores, a.status_atendimento, a.total
            FROM avulsos a
            LEFT JOIN clientes c ON c.id = a.id_cliente
            LEFT JOIN empresas e ON e.id = a.id_empresa
            WHERE a.status_atendimento NOT IN (3, 4)
                OR (a.status_alterado_em >= :inicio AND a.status_alterado_em < :fim)
            ORDER BY FIELD(a.prioridade,'ALTA','MEDIA','BAIXA'), a.id DESC
            """;
        var inicio = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).withDayOfMonth(1).atStartOfDay();
        return namedParameterJdbcTemplate.query(sql,
            new MapSqlParameterSource("inicio", inicio).addValue("fim", inicio.plusMonths(1)),
            (rs, row) -> AvulsoResponse.builder().id(rs.getInt("id")).prioridade(rs.getString("prioridade")).id_atendimento((Integer)rs.getObject("id_atendimento"))
                .nome_cliente(rs.getString("nome_cliente"))
                .data_inicio(rs.getTimestamp("data_inicio") == null ? null : rs.getTimestamp("data_inicio").toLocalDateTime())
                .executores(rs.getString("executores")).status_atendimento(rs.getInt("status_atendimento"))
                .total(rs.getDouble("total")).build());
    }
    public void bloquear(int id) {
        try {
            namedParameterJdbcTemplate.queryForObject("SELECT id FROM avulsos WHERE id = :id FOR UPDATE", new MapSqlParameterSource("id", id), Integer.class);
        } catch (EmptyResultDataAccessException e) {
            throw new DefaultErrorException("Ordem de servico nao encontrada.", HttpStatus.NOT_FOUND);
        }
    }
    public void salvarDadosRecebimento(int id, BigDecimal desconto, String observacoes) {
        namedParameterJdbcTemplate.update("UPDATE avulsos SET desconto_recebimento = :desconto, observacoes_recebimento = :observacoes WHERE id = :id",
            new MapSqlParameterSource("id", id).addValue("desconto", desconto).addValue("observacoes", observacoes));
    }
    public void salvarFormaPagamento(int id, String forma) {
        namedParameterJdbcTemplate.update("UPDATE avulsos SET forma_pagamento = :forma WHERE id = :id",
            new MapSqlParameterSource("id", id).addValue("forma", forma));
    }
    public void atribuirExecutor(int id, int idExecutor, String nome) {
        String atual = namedParameterJdbcTemplate.queryForObject("SELECT executores FROM avulsos WHERE id = :id FOR UPDATE",
            new MapSqlParameterSource("id", id), String.class);
        String executores = br.com.flinformatica.sistema_controle_equipamentos.utils.ExecutoresUtils.atribuirPrincipal(atual, idExecutor, nome);
        namedParameterJdbcTemplate.update("UPDATE avulsos SET executores = :executores WHERE id = :id",
            new MapSqlParameterSource("id", id).addValue("executores", executores));
    }
    private int statusInicial(int status) {
		return status >= 1 && status <= 5 ? status : 1;
	}

	public Map<String, Object> listarPorPagina(Integer limit, Integer page, PeriodoListagem periodo) {
		String sqlList = "SELECT avulsos.id as id, avulsos.prioridade,avulsos.id_atendimento, COALESCE(clientes.nome, empresas.nome_fantasia) as nome_cliente, COALESCE(clientes.documento, empresas.cnpj) as cpf_cnpj, avulsos.forma_pagamento as forma_pagamento, avulsos.executores, "
				+ " avulsos.data_inicio as data_inicio, avulsos.data_fim as data_fim, "
				+ " avulsos.status_atendimento as status_atendimento "
				+ "FROM avulsos LEFT JOIN clientes ON clientes.id = avulsos.id_cliente LEFT JOIN empresas ON empresas.id = avulsos.id_empresa "
				+ "WHERE 1=1";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", limit).addValue("offset",
				(page - 1) * limit);

		String datas = PeriodoListagem.filtro(periodo, "avulsos.data_inicio", params);
		try {
			List<AvulsoResponse> lista = namedParameterJdbcTemplate.query(sqlList + datas + " ORDER BY avulsos.id DESC LIMIT :limit OFFSET :offset", params, historicoMapper);

			String sqlCount = "SELECT COUNT(id) FROM avulsos WHERE 1=1" + datas;
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, params,
					Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);

			return resultado;

		} catch (EmptyResultDataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Nenhum atendimento avulso encontrada.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar os atendimentos avulsos na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Map<String, Object> listarPorAtributoEPagina(Integer limit, Integer page, String pesquisa, String tipoConsulta, PeriodoListagem periodo) {
		String whereClause = montarWherePesquisa(tipoConsulta);
		String sqlBase = " FROM avulsos LEFT JOIN clientes ON clientes.id = avulsos.id_cliente LEFT JOIN empresas ON empresas.id = avulsos.id_empresa WHERE 1=1 AND " + whereClause;
		String sqlList = "SELECT avulsos.id as id, avulsos.prioridade,avulsos.id_atendimento, COALESCE(clientes.nome, empresas.nome_fantasia) as nome_cliente, COALESCE(clientes.documento, empresas.cnpj) as cpf_cnpj,"
				+ " avulsos.forma_pagamento as forma_pagamento, avulsos.data_inicio as data_inicio, avulsos.data_fim as data_fim, "
				+ " avulsos.executores, avulsos.status_atendimento as status_atendimento "
				+ sqlBase;
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit)
				.addValue("pesquisa", pesquisa)
				.addValue("executorRegex", montarRegexExecutor(tipoConsulta, pesquisa));

		String datas = PeriodoListagem.filtro(periodo, "avulsos.data_inicio", params);
		try {
			List<AvulsoResponse> lista = namedParameterJdbcTemplate.query(sqlList + datas + " ORDER BY avulsos.id DESC LIMIT :limit OFFSET :offset", params, historicoMapper);

			String sqlCount = "SELECT COUNT(avulsos.id)" + sqlBase + datas;
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, params,
					Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);

			return resultado;

		} catch (EmptyResultDataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Nenhum atendimento avulso encontrada.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar os atendimentos avulsos na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private String montarWherePesquisa(String tipoConsulta) {
		if ("cpf".equalsIgnoreCase(tipoConsulta) || "cnpj".equalsIgnoreCase(tipoConsulta)) {
			return "COALESCE(clientes.documento, empresas.cnpj) LIKE CONCAT('%', :pesquisa, '%')";
		}
		if ("data_inicio".equalsIgnoreCase(tipoConsulta)) {
			return "DATE_FORMAT(data_inicio,'%d/%m/%Y') LIKE CONCAT('%', :pesquisa, '%')";
		}
		if ("executor_interno".equalsIgnoreCase(tipoConsulta) || "executor_externo".equalsIgnoreCase(tipoConsulta)) {
			return "EXISTS (SELECT 1 FROM JSON_TABLE(IF(JSON_VALID(executores), executores, JSON_ARRAY()), '$[*]' COLUMNS(executor_id INT PATH '$.id', executor_nome VARCHAR(255) PATH '$.nome')) ex WHERE ex.executor_nome LIKE CONCAT('%', :pesquisa, '%') AND " + ("executor_externo".equalsIgnoreCase(tipoConsulta) ? "ex.executor_id = 0" : "ex.executor_id > 0") + ")";
		}
		return "COALESCE(clientes.nome, empresas.nome_fantasia) LIKE CONCAT('%', :pesquisa, '%')";
	}

	private String montarRegexExecutor(String tipoConsulta, String pesquisa) {
		if (!"executor_interno".equalsIgnoreCase(tipoConsulta) && !"executor_externo".equalsIgnoreCase(tipoConsulta)) {
			return "";
		}

		String nomeEscapado = escaparRegexMysql(pesquisa == null ? "" : pesquisa);
		if ("executor_externo".equalsIgnoreCase(tipoConsulta)) {
			return "\"id\":0,\"nome\":\"[^\"]*" + nomeEscapado + "[^\"]*";
		}

		return "\"id\":[1-9][0-9]*,\"nome\":\"[^\"]*" + nomeEscapado + "[^\"]*";
	}

	private String escaparRegexMysql(String valor) {
		return valor
				.replace("\\", "\\\\")
				.replace(".", "\\.")
				.replace("*", "\\*")
				.replace("+", "\\+")
				.replace("?", "\\?")
				.replace("^", "\\^")
				.replace("$", "\\$")
				.replace("[", "\\[")
				.replace("]", "\\]")
				.replace("(", "\\(")
				.replace(")", "\\)")
				.replace("{", "\\{")
				.replace("}", "\\}")
				.replace("|", "\\|");
	}

	public AvulsoResponse buscarPorId(int id) {
		String sql = "SELECT avulsos.id as id, avulsos.prioridade,avulsos.id_atendimento, COALESCE(clientes.nome, empresas.nome_fantasia) as nome_cliente, avulsos.id_empresa, CASE WHEN avulsos.id_empresa IS NOT NULL THEN 'j' ELSE 'f' END as tipo_pessoa, COALESCE(clientes.documento, empresas.cnpj) as cpf_cnpj,"
				+ " empresas.ie as ie, empresas.razao_social as razao_social,avulsos.data_inicio as data_inicio, avulsos.data_fim as data_fim, avulsos.tipo_atendimento as tipo_atendimento, avulsos.executores as executores,"
				+ " avulsos.descricao as descricao,avulsos.observacoes as observacoes, COALESCE(clientes.cep, empresas.cep) as cep, COALESCE(clientes.endereco, empresas.endereco) as endereco, COALESCE(clientes.numero, empresas.numero) as numero, COALESCE(clientes.complemento, empresas.complemento) as complemento,"
				+ " COALESCE(clientes.bairro, empresas.bairro) as bairro, COALESCE(clientes.cidade, empresas.cidade) as cidade, COALESCE(clientes.uf, empresas.uf) as uf, COALESCE(clientes.telefone, empresas.telefone) as telefone, COALESCE(clientes.celular, empresas.celular) as celular, COALESCE(clientes.email, empresas.email) as email, avulsos.status_atendimento as status_atendimento,"
				+ " avulsos.motivo_cancelamento as motivo_cancelamento, COALESCE(clientes.contato, empresas.contato) as contato, avulsos.forma_pagamento as forma_pagamento, avulsos.deslocamento as deslocamento, avulsos.valor_deslocamento as valor_deslocamento, avulsos.total as total, avulsos.desconto_recebimento, avulsos.observacoes_recebimento "
				+ "FROM avulsos LEFT JOIN clientes ON clientes.id = avulsos.id_cliente LEFT JOIN empresas ON empresas.id = avulsos.id_empresa WHERE avulsos.id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			AvulsoResponse response = namedParameterJdbcTemplate.<AvulsoResponse>queryForObject(sql, params, historicoMapperPorId);
			if (response != null) {
				response.setPagamentos(listarPagamentosAvulso(id));
			}
			return response;

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum hist\u00f3rico encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar o hist\u00f3rico na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizar(AtualizarAvulsoRequest request, Integer idCliente, Integer idEmpresa) {
		String sql = "UPDATE avulsos set id_cliente = :id_cliente, id_empresa = :id_empresa, data_inicio = :data_inicio, data_fim = :data_fim,"
				+ " tipo_atendimento = :tipo_atendimento, executores = :executores, descricao = :descricao, observacoes = :observacoes,"
				+ " deslocamento = :deslocamento, valor_deslocamento = :valor_deslocamento, total = :total,prioridade=COALESCE(:prioridade,prioridade) WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id_cliente", idCliente)
				.addValue("id_empresa", idEmpresa).addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim()).addValue("tipo_atendimento", request.getTipo_atendimento())
				.addValue("executores", request.getExecutores()).addValue("descricao", request.getDescricao())
				.addValue("observacoes", request.getObservacoes())
				.addValue("forma_pagamento", request.getForma_pagamento())
				.addValue("deslocamento", request.getDeslocamento()).addValue("valor_deslocamento", request.getValor_deslocamento())
				.addValue("total", request.getTotal()).addValue("id", request.getId()).addValue("prioridade",request.getPrioridade());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizar(AtualizarAvulsoRequest request) {
		atualizar(request, null, null);
	}

	public void alterarStatus(int id, int status, String motivo_cancelamento, String observacoes) {
		String sql = "UPDATE avulsos set status_alterado_em = CASE WHEN status_atendimento <> :status_atendimento THEN :agora ELSE status_alterado_em END, status_atendimento = :status_atendimento, "
				+ " motivo_cancelamento = :motivo_cancelamento, observacoes = :observacoes"
				+ " WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("status_atendimento", status)
                .addValue("agora", LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo")))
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

	public void excluir(Integer id) {
		String sql = "DELETE FROM avulsos WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao excluir o dado na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void removerPagamentosAvulso(int idAvulso) {
		String sql = "DELETE FROM avulso_pagamentos WHERE id_avulso = :idAvulso";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource("idAvulso", idAvulso));
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao remover pagamentos da ordem de servico.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int inserirPagamentoAvulso(int idAvulso, String codigo, LocalDateTime dataPagamento, String formaPagamento,
			BigDecimal valorPago, String observacoes) {
		String sql = """
				INSERT INTO avulso_pagamentos (
					codigo, id_avulso, data_pagamento, forma_pagamento, valor_pago, observacoes
				) VALUES (
					:codigo, :idAvulso, :dataPagamento, :formaPagamento, :valorPago, :observacoes
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("codigo", codigo)
				.addValue("idAvulso", idAvulso)
				.addValue("dataPagamento", dataPagamento)
				.addValue("formaPagamento", formaPagamento)
				.addValue("valorPago", valorPago)
				.addValue("observacoes", observacoes);
		try {
			KeyHolder keyHolder = new GeneratedKeyHolder();
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao registrar pagamento da ordem de servico.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<PagamentoResponse> listarPagamentosAvulso(int idAvulso) {
		String sql = "SELECT * FROM avulso_pagamentos WHERE id_avulso = :idAvulso ORDER BY data_pagamento ASC, id ASC";
		try {
			return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("idAvulso", idAvulso), pagamentoMapper);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar pagamentos da ordem de servico.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

    public void registrarTrocoPagamento(int idPagamento, BigDecimal troco) {
        namedParameterJdbcTemplate.update("UPDATE avulso_pagamentos SET troco = :troco WHERE id = :id",
                new MapSqlParameterSource("id", idPagamento).addValue("troco", troco));
    }
}
