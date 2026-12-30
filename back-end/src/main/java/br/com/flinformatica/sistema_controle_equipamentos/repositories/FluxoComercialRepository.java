package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ContagemDinheiro;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoCaixaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Collections;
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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaFechamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoPagamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OrigemComercialDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OutboxEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoItemResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.PagamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class FluxoComercialRepository {
    public int bloquearOs(int id) {
        var estados = namedParameterJdbcTemplate.queryForList(
                "SELECT status_atendimento FROM ordens_servico WHERE id=:id FOR UPDATE",
                new MapSqlParameterSource("id", id), Integer.class);
        if (estados.isEmpty()) throw new DefaultErrorException("OS nao encontrada.", HttpStatus.NOT_FOUND);
        return estados.get(0);
    }

    public void bloquearVenda(int id) {
        namedParameterJdbcTemplate.queryForList("SELECT id FROM vendas WHERE id=:id FOR UPDATE",
                new MapSqlParameterSource("id", id), Integer.class);
    }

    public void bloquearOrcamento(int id) {
        namedParameterJdbcTemplate.queryForList("SELECT id FROM orcamentos WHERE id=:id FOR UPDATE",
                new MapSqlParameterSource("id", id), Integer.class);
    }

    public boolean possuiVendaFinalizada(int os) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
                AvulsoRepository.SQL_VENDA_FINALIZADA, new MapSqlParameterSource("id", os), Boolean.class));
    }

    public void exigirDecisaoOrcamento(int id) {
        if (Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
                AvulsoRepository.SQL_ORCAMENTO_PENDENTE, new MapSqlParameterSource("id", id), Boolean.class))) {
            throw new DefaultErrorException("Aprove ou reprove o orcamento da OS antes de avancar.", HttpStatus.CONFLICT);
        }
    }

    public void bloquearOsParaRascunho(int id) {
        var estados=namedParameterJdbcTemplate.queryForList("SELECT status_atendimento FROM ordens_servico WHERE id=:id FOR UPDATE",new MapSqlParameterSource("id",id),Integer.class);
        if(estados.isEmpty())throw new DefaultErrorException("OS nao encontrada.",HttpStatus.NOT_FOUND);
        exigirDecisaoOrcamento(id);
        if(estados.get(0)==4||estados.get(0)==6)throw new DefaultErrorException("Nao e possivel preparar venda de OS cancelada ou concluida.",HttpStatus.CONFLICT);
        Integer recebimentos=namedParameterJdbcTemplate.queryForObject("SELECT (SELECT COUNT(*) FROM ordem_servico_pagamentos WHERE id_ordem_servico=:id) + IF(total>0 AND UPPER(TRIM(COALESCE(forma_pagamento,''))) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO'),1,0) FROM ordens_servico WHERE id=:id",new MapSqlParameterSource("id",id),Integer.class);
        if(recebimentos!=null&&recebimentos>0)throw new DefaultErrorException("A OS possui recebimentos historicos. Confira o financeiro.",HttpStatus.CONFLICT);
    }
    public void finalizarRascunho(int id) {
        namedParameterJdbcTemplate.update("UPDATE vendas SET status='FINALIZADA',data_venda=:agora WHERE id=:id AND status='RASCUNHO'",new MapSqlParameterSource("id",id).addValue("agora",LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"))));
    }
    public void ajustarEstoqueOs(int venda,List<OrcamentoItemResponse> anteriores,List<OrcamentoItemResponse> novos) {
        Boolean baixado=namedParameterJdbcTemplate.queryForObject("SELECT estoque_baixado FROM vendas WHERE id=:id",new MapSqlParameterSource("id",venda),Boolean.class);
        // NULL identifica vendas anteriores ao controle de estoque, preservando o historico.
        if(baixado==null)return;
        var deltas=new java.util.TreeMap<Integer,java.math.BigDecimal>();
        if(baixado)for(var item:anteriores)if("PRODUTO".equals(item.getTipo_item())&&item.getId_produto()!=null)deltas.merge(item.getId_produto(),item.getQuantidade(),java.math.BigDecimal::add);
        for(var item:novos)if("PRODUTO".equals(item.getTipo_item())){
            if(item.getId_produto()==null)throw new DefaultErrorException("Selecione o produto para controlar a saida de estoque.",HttpStatus.BAD_REQUEST);
            deltas.merge(item.getId_produto(),item.getQuantidade().negate(),java.math.BigDecimal::add);
        }
        for(var delta:deltas.entrySet()){
            var p=new MapSqlParameterSource("id",delta.getKey()).addValue("delta",delta.getValue());
            var estoques=namedParameterJdbcTemplate.queryForList("SELECT estoque_atual FROM produtos WHERE codigo=:id FOR UPDATE",p,java.math.BigDecimal.class);
            if(estoques.isEmpty()||estoques.get(0).add(delta.getValue()).signum()<0)throw new DefaultErrorException("Estoque insuficiente para o produto #"+delta.getKey()+".",HttpStatus.CONFLICT);
            namedParameterJdbcTemplate.update("UPDATE produtos SET estoque_atual=estoque_atual+:delta WHERE codigo=:id",p);
        }
        namedParameterJdbcTemplate.update("UPDATE vendas SET estoque_baixado=TRUE WHERE id=:id",new MapSqlParameterSource("id",venda));
    }
    public Integer buscarVendaPorOs(int id) {
        var ids=namedParameterJdbcTemplate.queryForList("SELECT v.id FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE (v.id_ordem_servico=:id OR o.id_ordem_servico=:id) AND v.status IN ('RASCUNHO','FINALIZADA') ORDER BY v.id DESC LIMIT 1",new MapSqlParameterSource("id",id),Integer.class);
        return ids.isEmpty()?null:ids.get(0);
    }
    public void bloquearOsParaVenda(int id) {
        var estados=namedParameterJdbcTemplate.queryForList("SELECT status_atendimento FROM ordens_servico WHERE id=:id FOR UPDATE",new MapSqlParameterSource("id",id),Integer.class);
        if(estados.isEmpty())throw new DefaultErrorException("OS nao encontrada.",HttpStatus.NOT_FOUND);
        exigirDecisaoOrcamento(id);
        Integer vinculada=buscarVendaPorOs(id);
        boolean jaPaga=vinculada!=null&&"FINALIZADA".equals(buscarVendaPorId(vinculada).getStatus());
        if(estados.getFirst()==6 && !jaPaga){
            VendaResponse preparacao=buscarPreparacaoOs(id);
            if(preparacao!=null&&"FINALIZADA".equals(preparacao.getStatus()))return;
        }
        if(estados.get(0)!=3 && !(estados.get(0)==6&&jaPaga))throw new DefaultErrorException("A OS precisa estar em Finalizado antes de concluir pela venda.",HttpStatus.CONFLICT);
        Integer recebimentos=namedParameterJdbcTemplate.queryForObject("SELECT (SELECT COUNT(*) FROM ordem_servico_pagamentos WHERE id_ordem_servico=:id) + IF(total>0 AND UPPER(TRIM(COALESCE(forma_pagamento,''))) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO'),1,0) FROM ordens_servico WHERE id=:id",new MapSqlParameterSource("id",id),Integer.class);
        if(recebimentos!=null&&recebimentos>0 && !jaPaga)throw new DefaultErrorException("Esta OS possui recebimentos historicos. Confira o financeiro antes de gerar outra cobranca.",HttpStatus.CONFLICT);
    }
    public void vincularVendaOs(int venda,int os) {
        namedParameterJdbcTemplate.update("UPDATE vendas SET id_ordem_servico=:os,estoque_baixado=FALSE WHERE id=:venda",new MapSqlParameterSource("os",os).addValue("venda",venda));
    }
    public void concluirOsPaga(int id) {
        namedParameterJdbcTemplate.update("UPDATE ordens_servico SET status_atendimento=6,status_alterado_em=NOW() WHERE id=:id AND status_atendimento=3",new MapSqlParameterSource("id",id));
    }

    public Integer empresaDoChamado(int os) {
        return namedParameterJdbcTemplate.queryForObject("""
                SELECT c.id_empresa FROM ordens_servico a
                LEFT JOIN chamados c ON c.id = a.id_chamado AND c.id_empresa = a.id_empresa
                WHERE a.id = :id
                """, new MapSqlParameterSource("id", os), Integer.class);
    }

    public boolean servicosCobertosPorContrato(int os) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM ordens_servico a JOIN empresas e ON e.id=a.id_empresa
                    WHERE a.id=:os AND e.possui_contrato
                      AND (e.data_inicio IS NULL OR DATE(e.data_inicio)<=COALESCE(DATE(a.data_inicio),:hoje))
                      AND (e.data_fim IS NULL OR DATE(e.data_fim)>=COALESCE(DATE(a.data_inicio),:hoje))
                )
                """, new MapSqlParameterSource("os",os).addValue("hoje",LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"))),Boolean.class));
    }

    public VendaResponse buscarPreparacaoOs(int os) {
        var registros = namedParameterJdbcTemplate.queryForList("SELECT dados FROM os_preparacoes WHERE id_os=:os",
                new MapSqlParameterSource("os",os),String.class);
        if (registros.isEmpty()) return null;
        try {
            return objectMapper.readValue(registros.getFirst(), VendaResponse.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erro ao carregar os itens da OS.", e);
        }
    }

    public void salvarPreparacaoOs(VendaResponse preparacao) {
        try {
            var params = new MapSqlParameterSource("os",preparacao.getId_ordem_servico())
                    .addValue("dados",objectMapper.writeValueAsString(preparacao));
            namedParameterJdbcTemplate.update("""
                    INSERT INTO os_preparacoes(id_os,dados) VALUES(:os,:dados)
                    ON DUPLICATE KEY UPDATE dados=:dados
                    """,params);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erro ao gravar os itens da OS.", e);
        }
    }

    public void concluirOsSemVenda(int os, Integer rascunhoLegado) {
        if (rascunhoLegado != null) {
            namedParameterJdbcTemplate.update("""
                    UPDATE vendas SET status='CANCELADA',cancelado_em=NOW(),motivo_cancelamento='OS concluída sem cobrança'
                    WHERE id=:venda AND status='RASCUNHO'
                    """,
                    new MapSqlParameterSource("venda",rascunhoLegado));
        }
        namedParameterJdbcTemplate.update("""
                UPDATE ordens_servico SET status_atendimento=6,status_alterado_em=NOW(),
                    total=0,desconto_recebimento=0,forma_pagamento=NULL
                WHERE id=:os AND status_atendimento=3
                """,new MapSqlParameterSource("os",os));
    }

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	private final ObjectMapper objectMapper;

	private final RowMapper<OrcamentoResponse> orcamentoMapper = (rs, rowNum) -> OrcamentoResponse.builder()
			.id(rs.getInt("id"))
			.codigo(rs.getString("codigo"))
			.origem_tipo(rs.getString("origem_tipo"))
			.id_chamado((Integer) rs.getObject("id_chamado"))
			.id_manutencao((Integer) rs.getObject("id_manutencao"))
			.id_ordem_servico((Integer) rs.getObject("id_ordem_servico"))
			.cliente_nome(rs.getString("cliente_nome"))
			.cliente_documento(rs.getString("cliente_documento"))
			.status(rs.getString("status"))
			.validade_em(rs.getObject("validade_em", LocalDate.class))
			.aprovado_em(getLocalDateTime(rs, "aprovado_em"))
			.desconto_financeiro(rs.getBigDecimal("desconto_financeiro"))
			.acrescimo_financeiro(rs.getBigDecimal("acrescimo_financeiro"))
			.subtotal(rs.getBigDecimal("subtotal"))
			.total_desconto(rs.getBigDecimal("total_desconto"))
			.total_acrescimo(rs.getBigDecimal("total_acrescimo"))
			.total_geral(rs.getBigDecimal("total_geral"))
			.observacoes(rs.getString("observacoes"))
			.criado_em(getLocalDateTime(rs, "criado_em"))
			.atualizado_em(getLocalDateTime(rs, "atualizado_em"))
			.itens(Collections.emptyList())
			.build();

	private final RowMapper<OrcamentoItemResponse> orcamentoItemMapper = (rs, rowNum) -> OrcamentoItemResponse.builder()
			.id(rs.getInt("id"))
			.tipo_item(rs.getString("tipo_item"))
			.id_produto((Integer) rs.getObject("id_produto"))
			.codigo_servico((Integer) rs.getObject("codigo_servico"))
			.descricao(rs.getString("descricao"))
			.quantidade(rs.getBigDecimal("quantidade"))
			.valor_unitario(rs.getBigDecimal("valor_unitario"))
			.percentual_desconto(rs.getBigDecimal("percentual_desconto"))
			.valor_desconto(rs.getBigDecimal("valor_desconto"))
			.valor_total(rs.getBigDecimal("valor_total"))
			.ordem(rs.getInt("ordem"))
			.criado_em(getLocalDateTime(rs, "criado_em"))
			.atualizado_em(getLocalDateTime(rs, "atualizado_em"))
			.build();

	private final RowMapper<VendaResponse> vendaMapper = (rs, rowNum) -> VendaResponse.builder()
			.id(rs.getInt("id"))
			.codigo(rs.getString("codigo"))
			.id_orcamento((Integer) rs.getObject("id_orcamento"))
            .id_ordem_servico((Integer) rs.getObject("id_ordem_servico"))
			.origem_tipo(rs.getString("origem_tipo"))
			.cliente_nome(rs.getString("cliente_nome"))
			.cliente_documento(rs.getString("cliente_documento"))
			.status(rs.getString("status"))
			.data_venda(getLocalDateTime(rs, "data_venda"))
			.forma_pagamento(rs.getString("forma_pagamento"))
			.subtotal(rs.getBigDecimal("subtotal"))
			.total_desconto(rs.getBigDecimal("total_desconto"))
			.total_acrescimo(rs.getBigDecimal("total_acrescimo"))
			.total_geral(rs.getBigDecimal("total_geral"))
			.observacoes(rs.getString("observacoes"))
			.criado_em(getLocalDateTime(rs, "criado_em"))
			.atualizado_em(getLocalDateTime(rs, "atualizado_em"))
			.itens(Collections.emptyList())
			.pagamentos(Collections.emptyList())
			.build();

	private final RowMapper<PagamentoResponse> pagamentoMapper = (rs, rowNum) -> PagamentoResponse.builder()
			.id(rs.getInt("id"))
			.codigo(rs.getString("codigo"))
			.id_venda((Integer) rs.getObject("id_venda"))
			.data_pagamento(getLocalDateTime(rs, "data_pagamento"))
			.forma_pagamento(rs.getString("forma_pagamento"))
			.valor_pago(rs.getBigDecimal("valor_pago"))
			.troco(rs.getBigDecimal("troco"))
			.observacoes(rs.getString("observacoes"))
			.criado_em(getLocalDateTime(rs, "criado_em"))
			.build();

	private final RowMapper<CaixaResumoPagamentoResponse> caixaResumoPagamentoMapper = (rs, rowNum) -> CaixaResumoPagamentoResponse.builder()
			.forma_pagamento(rs.getString("forma_pagamento"))
			.valor_total(rs.getBigDecimal("valor_total"))
			.valor_recebido(rs.getBigDecimal("valor_recebido"))
            .valor_entregue(rs.getBigDecimal("valor_entregue"))
            .valor_troco(rs.getBigDecimal("valor_troco"))
			.build();

	private final RowMapper<CaixaFechamentoResponse> caixaFechamentoMapper = (rs, rowNum) -> CaixaFechamentoResponse.builder()
			.id(rs.getInt("id"))
			.data_referencia(rs.getObject("data_referencia", LocalDate.class))
			.fechado_em(getLocalDateTime(rs, "fechado_em"))
			.valor_total(rs.getBigDecimal("valor_total"))
			.valor_informado(rs.getBigDecimal("valor_informado"))
			.valor_quebra(rs.getBigDecimal("valor_quebra"))
			.observacoes(rs.getString("observacoes"))
			.itens(Collections.emptyList())
			.build();

	public OrigemComercialDTO buscarOrigem(String origemTipo, int origemId) {
		String tipoNormalizado = normalizeOrigem(origemTipo);
		String sql;
		if ("ATENDIMENTO".equals(tipoNormalizado)) {
			sql = """
					SELECT a.id AS origem_id, 'ATENDIMENTO' AS origem_tipo, e.nome_fantasia AS cliente_nome,
					       e.cnpj AS cliente_documento, a.observacoes
					FROM chamados a
					INNER JOIN empresas e ON e.id = a.id_empresa
					WHERE a.id = :origemId
					""";
		} else if ("MANUTENCAO".equals(tipoNormalizado)) {
			sql = """
					SELECT m.id AS origem_id, 'MANUTENCAO' AS origem_tipo, e.nome_fantasia AS cliente_nome,
					       e.cnpj AS cliente_documento, m.observacoes
					FROM manutencao m
					INNER JOIN equipamentos eq ON eq.id = m.id_equipamento
					INNER JOIN empresas e ON e.id = eq.id_empresa
					WHERE m.id = :origemId
					""";
		} else if ("AVULSO".equals(tipoNormalizado)) {
			sql = """
					SELECT a.id AS origem_id, 'AVULSO' AS origem_tipo,
					       COALESCE(c.nome, e.nome_fantasia) AS cliente_nome,
					       COALESCE(c.documento, e.cnpj) AS cliente_documento, a.observacoes
					FROM ordens_servico a
					LEFT JOIN clientes c ON c.id = a.id_cliente
					LEFT JOIN empresas e ON e.id = a.id_empresa
					WHERE a.id = :origemId
					""";
		} else {
			throw new DefaultErrorException("Origem comercial invalida.", HttpStatus.BAD_REQUEST);
		}

		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("origemId", origemId),
					(rs, rowNum) -> OrigemComercialDTO.builder()
							.origemId(rs.getInt("origem_id"))
							.origemTipo(rs.getString("origem_tipo"))
							.clienteNome(rs.getString("cliente_nome"))
							.clienteDocumento(rs.getString("cliente_documento"))
							.observacoes(rs.getString("observacoes"))
							.build());
		} catch (EmptyResultDataAccessException exception) {
			throw new DefaultErrorException("Origem comercial nao encontrada.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar a origem comercial.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Integer buscarUltimoIdOrcamentoPorOrigem(String origemTipo, int origemId) {
		String tipoNormalizado = normalizeOrigem(origemTipo);
		String sql = switch (tipoNormalizado) {
		case "ATENDIMENTO" -> "SELECT id FROM orcamentos WHERE id_chamado = :origemId AND status IN ('ABERTO', 'REABERTO') ORDER BY id DESC LIMIT 1";
		case "MANUTENCAO" -> "SELECT id FROM orcamentos WHERE id_manutencao = :origemId AND status IN ('ABERTO', 'REABERTO') ORDER BY id DESC LIMIT 1";
		case "AVULSO" -> "SELECT id FROM orcamentos WHERE id_ordem_servico = :origemId AND status IN ('ABERTO', 'REABERTO') ORDER BY id DESC LIMIT 1";
		default -> throw new DefaultErrorException("Origem comercial invalida.", HttpStatus.BAD_REQUEST);
		};
		try {
			return namedParameterJdbcTemplate.queryForObject(sql, new MapSqlParameterSource("origemId", origemId), Integer.class);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o orcamento da origem.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Integer buscarUltimoIdOrcamentoPorOrigemQualquerStatus(String origemTipo, int origemId) {
		String tipoNormalizado = normalizeOrigem(origemTipo);
		String sql = switch (tipoNormalizado) {
		case "ATENDIMENTO" -> "SELECT id FROM orcamentos WHERE id_chamado = :origemId ORDER BY id DESC LIMIT 1";
		case "MANUTENCAO" -> "SELECT id FROM orcamentos WHERE id_manutencao = :origemId ORDER BY id DESC LIMIT 1";
		case "AVULSO" -> "SELECT id FROM orcamentos WHERE id_ordem_servico = :origemId ORDER BY (status NOT IN ('APROVADO','REJEITADO')) DESC, id DESC LIMIT 1";
		default -> throw new DefaultErrorException("Origem comercial invalida.", HttpStatus.BAD_REQUEST);
		};
		try {
			return namedParameterJdbcTemplate.queryForObject(sql, new MapSqlParameterSource("origemId", origemId), Integer.class);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o ultimo orcamento da origem.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Integer buscarIdPdvAtivo() {
		String sql = """
				SELECT o.id
				FROM orcamentos o
				LEFT JOIN vendas v ON v.id_orcamento = o.id
				WHERE o.origem_tipo = 'PDV'
				  AND o.status IN ('ABERTO', 'REABERTO')
				  AND v.id IS NULL
				ORDER BY o.id DESC
				LIMIT 1
				""";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql, new MapSqlParameterSource(), Integer.class);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o PDV em aberto.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int inserirOrcamento(String codigo, OrigemComercialDTO origem, String observacoes, Integer idUsuarioCriacao) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = """
				INSERT INTO orcamentos (
					id_usuario_criacao, codigo, origem_tipo, id_chamado, id_manutencao, id_ordem_servico, cliente_nome,
					cliente_documento, status, observacoes
				) VALUES (
					:idUsuarioCriacao, :codigo, :origemTipo, :idAtendimento, :idManutencao, :idAvulso, :clienteNome,
					:clienteDocumento, :status, :observacoes
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("idUsuarioCriacao", idUsuarioCriacao)
				.addValue("codigo", codigo)
				.addValue("origemTipo", origem.getOrigemTipo())
				.addValue("idAtendimento", "ATENDIMENTO".equals(origem.getOrigemTipo()) ? origem.getOrigemId() : null)
				.addValue("idManutencao", "MANUTENCAO".equals(origem.getOrigemTipo()) ? origem.getOrigemId() : null)
				.addValue("idAvulso", "AVULSO".equals(origem.getOrigemTipo()) ? origem.getOrigemId() : null)
				.addValue("clienteNome", origem.getClienteNome())
				.addValue("clienteDocumento", origem.getClienteDocumento())
				.addValue("status", "ABERTO")
				.addValue("observacoes", observacoes);
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao gerar o orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizarCodigoOrcamento(int idOrcamento, String codigo) {
		String sql = "UPDATE orcamentos SET codigo = :codigo WHERE id = :id";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
					.addValue("codigo", codigo)
					.addValue("id", idOrcamento));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao atualizar o codigo do orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public OrcamentoResponse buscarOrcamentoPorId(int id) {
		String sql = "SELECT * FROM orcamentos WHERE id = :id";
		try {
			OrcamentoResponse orcamento = namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("id", id), orcamentoMapper);
			orcamento.setItens(listarItensOrcamento(id));
			return orcamento;
		} catch (EmptyResultDataAccessException exception) {
			throw new DefaultErrorException("Orcamento nao encontrado.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public OrcamentoResponse buscarOrcamentoPorOrigem(String origemTipo, int origemId) {
		Integer id = "AVULSO".equalsIgnoreCase(origemTipo)
                ? buscarUltimoIdOrcamentoPorOrigemQualquerStatus(origemTipo, origemId)
                : buscarUltimoIdOrcamentoPorOrigem(origemTipo, origemId);
		if (id == null) {
			throw new DefaultErrorException("Orcamento da origem nao encontrado.", HttpStatus.NOT_FOUND);
		}
		return buscarOrcamentoPorId(id);
	}

	public Map<String, Object> listarOrcamentosPorPagina(int limit, int page, String pesquisa, String origemTipo, PeriodoListagem periodo) {
		String filtro = buildLikeFilter(pesquisa);
		String origemFiltro = normalizeOrigemFilter(origemTipo);
		String sql = """
				SELECT *
				FROM orcamentos
				WHERE (:origemTipo IS NULL OR origem_tipo = :origemTipo)
				  AND (:pesquisa IS NULL
				       OR UPPER(COALESCE(codigo, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(cliente_nome, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(cliente_documento, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(origem_tipo, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(status, '')) LIKE :pesquisa)
				%s %s
				LIMIT :limit OFFSET :offset
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("origemTipo", origemFiltro)
				.addValue("pesquisa", filtro)
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit);
		String sqlTotal = """
				SELECT COUNT(id)
				FROM orcamentos
				WHERE (:origemTipo IS NULL OR origem_tipo = :origemTipo)
				  AND (:pesquisa IS NULL
				       OR UPPER(COALESCE(codigo, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(cliente_nome, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(cliente_documento, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(origem_tipo, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(status, '')) LIKE :pesquisa)
				""";
        String datas = PeriodoListagem.filtro(periodo, "criado_em", params);
		try {
			List<OrcamentoResponse> lista = namedParameterJdbcTemplate.query(sql.formatted(datas, OrdenacaoPagina.ORCAMENTOS.sql()), params, orcamentoMapper);
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlTotal + datas, params, Integer.class);
			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);
			return resultado;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao listar os orcamentos.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<OrcamentoItemResponse> listarItensOrcamento(int idOrcamento) {
		String sql = "SELECT * FROM orcamento_itens WHERE id_orcamento = :idOrcamento ORDER BY ordem ASC, id ASC";
		try {
			return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("idOrcamento", idOrcamento), orcamentoItemMapper);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar itens do orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void removerItensOrcamento(int idOrcamento) {
		String sql = "DELETE FROM orcamento_itens WHERE id_orcamento = :idOrcamento";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource("idOrcamento", idOrcamento));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao atualizar itens do orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void inserirItemOrcamento(int idOrcamento, OrcamentoItemResponse item) {
		String sql = """
				INSERT INTO orcamento_itens (
					id_orcamento, tipo_item, id_produto, codigo_servico, descricao, quantidade,
					valor_unitario, percentual_desconto, valor_desconto, valor_total, ordem
				) VALUES (
					:idOrcamento, :tipoItem, :idProduto, :codigoServico, :descricao, :quantidade,
					:valorUnitario, :percentualDesconto, :valorDesconto, :valorTotal, :ordem
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("idOrcamento", idOrcamento)
				.addValue("tipoItem", item.getTipo_item())
				.addValue("idProduto", item.getId_produto())
				.addValue("codigoServico", item.getCodigo_servico())
				.addValue("descricao", item.getDescricao())
				.addValue("quantidade", item.getQuantidade())
				.addValue("valorUnitario", item.getValor_unitario())
				.addValue("percentualDesconto", item.getPercentual_desconto())
				.addValue("valorDesconto", item.getValor_desconto())
				.addValue("valorTotal", item.getValor_total())
				.addValue("ordem", item.getOrdem());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao gravar item do orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizarResumoOrcamento(int idOrcamento, String clienteNome, String clienteDocumento, LocalDate validadeEm,
			BigDecimal descontoFinanceiro, BigDecimal acrescimoFinanceiro, BigDecimal subtotal, BigDecimal totalDesconto,
			BigDecimal totalAcrescimo, BigDecimal totalGeral, String status, String observacoes) {
		String sql = """
				UPDATE orcamentos
				SET cliente_nome = :clienteNome,
				    cliente_documento = :clienteDocumento,
				    validade_em = :validadeEm,
				    desconto_financeiro = :descontoFinanceiro,
				    acrescimo_financeiro = :acrescimoFinanceiro,
				    subtotal = :subtotal,
				    total_desconto = :totalDesconto,
				    total_acrescimo = :totalAcrescimo,
				    total_geral = :totalGeral,
				    status = :status,
				    observacoes = :observacoes
				WHERE id = :id
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("clienteNome", clienteNome)
				.addValue("clienteDocumento", clienteDocumento)
				.addValue("validadeEm", validadeEm)
				.addValue("descontoFinanceiro", descontoFinanceiro)
				.addValue("acrescimoFinanceiro", acrescimoFinanceiro)
				.addValue("subtotal", subtotal)
				.addValue("totalDesconto", totalDesconto)
				.addValue("totalAcrescimo", totalAcrescimo)
				.addValue("totalGeral", totalGeral)
				.addValue("status", status)
				.addValue("observacoes", observacoes)
				.addValue("id", idOrcamento);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consolidar o orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int inserirVenda(String codigo, OrcamentoResponse orcamento, String formaPagamento,
			String observacoes, Integer idUsuarioCriacao) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = """
				INSERT INTO vendas (
					id_usuario_criacao, codigo, id_orcamento, origem_tipo, cliente_nome, cliente_documento, status, forma_pagamento,
					subtotal, total_desconto, total_acrescimo, total_geral, observacoes
				) VALUES (
					:idUsuarioCriacao, :codigo, :idOrcamento, :origemTipo, :clienteNome, :clienteDocumento, :status, :formaPagamento,
					:subtotal, :totalDesconto, :totalAcrescimo, :totalGeral, :observacoes
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("idUsuarioCriacao", idUsuarioCriacao)
				.addValue("codigo", codigo)
				.addValue("idOrcamento", orcamento.getId())
				.addValue("origemTipo", "PDV")
				.addValue("clienteNome", orcamento.getCliente_nome())
				.addValue("clienteDocumento", orcamento.getCliente_documento())
				.addValue("status", "FINALIZADA")
				.addValue("formaPagamento", formaPagamento)
				.addValue("subtotal", orcamento.getSubtotal())
				.addValue("totalDesconto", orcamento.getTotal_desconto())
				.addValue("totalAcrescimo", orcamento.getTotal_acrescimo())
				.addValue("totalGeral", orcamento.getTotal_geral())
				.addValue("observacoes", observacoes);
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao gerar a venda.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int inserirVendaDireta(String origemTipo, String clienteNome, String clienteDocumento, String formaPagamento,
			BigDecimal subtotal, BigDecimal totalDesconto, BigDecimal totalAcrescimo,
			BigDecimal totalGeral, String observacoes, String status, Integer idUsuarioCriacao) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = """
				INSERT INTO vendas (
					id_usuario_criacao, codigo, id_orcamento, origem_tipo, cliente_nome, cliente_documento, status, forma_pagamento,
					subtotal, total_desconto, total_acrescimo, total_geral, observacoes
				) VALUES (
					:idUsuarioCriacao, NULL, NULL, :origemTipo, :clienteNome, :clienteDocumento, :status, :formaPagamento,
					:subtotal, :totalDesconto, :totalAcrescimo, :totalGeral, :observacoes
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("idUsuarioCriacao", idUsuarioCriacao)
				.addValue("origemTipo", origemTipo)
				.addValue("clienteNome", clienteNome)
				.addValue("clienteDocumento", clienteDocumento)
				.addValue("status", status)
				.addValue("formaPagamento", formaPagamento)
				.addValue("subtotal", subtotal)
				.addValue("totalDesconto", totalDesconto)
				.addValue("totalAcrescimo", totalAcrescimo)
				.addValue("totalGeral", totalGeral)
				.addValue("observacoes", observacoes);
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao criar a venda.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void inserirItemVenda(int idVenda, OrcamentoItemResponse item) {
		String sql = """
				INSERT INTO venda_itens (
					id_venda, tipo_item, id_produto, codigo_servico, descricao, quantidade,
					valor_unitario, percentual_desconto, valor_desconto, valor_total, valor_custo_unitario
				) VALUES (
					:idVenda, :tipoItem, :idProduto, :codigoServico, :descricao, :quantidade,
					:valorUnitario, :percentualDesconto, :valorDesconto, :valorTotal,
                    CASE WHEN :tipoItem = 'PRODUTO' THEN COALESCE((
                        SELECT i.valor_unitario
                        FROM compra_itens i JOIN compras c ON c.id=i.id_compra
                        WHERE i.id_produto=:idProduto AND c.status='CONFIRMADA'
                        ORDER BY c.data_compra DESC, c.id DESC, i.id DESC
                        LIMIT 1
                    ), (SELECT NULLIF(p.valor_custo,0) FROM produtos p WHERE p.codigo=:idProduto)) ELSE 0 END
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("idVenda", idVenda)
				.addValue("tipoItem", item.getTipo_item())
				.addValue("idProduto", item.getId_produto())
				.addValue("codigoServico", item.getCodigo_servico())
				.addValue("descricao", item.getDescricao())
				.addValue("quantidade", item.getQuantidade())
				.addValue("valorUnitario", item.getValor_unitario())
				.addValue("percentualDesconto", item.getPercentual_desconto())
				.addValue("valorDesconto", item.getValor_desconto())
				.addValue("valorTotal", item.getValor_total());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao gravar item da venda.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public int inserirPagamento(int idVenda, String codigo, LocalDateTime dataPagamento, String formaPagamento,
			BigDecimal valorPago, String observacoes) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = """
				INSERT INTO pagamentos (
					codigo, id_venda, data_pagamento, forma_pagamento, valor_pago, observacoes
				) VALUES (
					:codigo, :idVenda, :dataPagamento, :formaPagamento, :valorPago, :observacoes
				)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("codigo", codigo)
				.addValue("idVenda", idVenda)
				.addValue("dataPagamento", dataPagamento)
				.addValue("formaPagamento", formaPagamento)
				.addValue("valorPago", valorPago)
				.addValue("observacoes", observacoes);
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao registrar pagamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void aprovarOrcamento(int idOrcamento, LocalDateTime aprovadoEm) {
		String sql = "UPDATE orcamentos SET status = 'APROVADO', aprovado_em = :aprovadoEm WHERE id = :id";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
					.addValue("aprovadoEm", aprovadoEm)
					.addValue("id", idOrcamento));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao aprovar o orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void finalizarOsPorRejeicao(int os, int orcamento, String motivo) {
        // A mudança de status aciona o mesmo gatilho de encerramento do quadro.
        namedParameterJdbcTemplate.update("""
            UPDATE ordens_servico
            SET status_alterado_em = IF(status_atendimento = 3, status_alterado_em, :agora),
                status_atendimento = 3,
                observacoes = CONCAT_WS(CHAR(10), NULLIF(observacoes, ''),
                    CONCAT('[', DATE_FORMAT(:agora, '%d/%m/%Y %H:%i'), '] OS finalizada. Orçamento ',
                           :orcamento, ' rejeitado. Justificativa: ', :motivo))
            WHERE id = :os AND status_atendimento IN (1,2,3,5)
            """, new MapSqlParameterSource("os", os).addValue("orcamento", orcamento)
                .addValue("motivo", motivo).addValue("agora", LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"))));
    }

    public void rejeitarOrcamento(int idOrcamento, String observacoes) {
		String sql = """
				UPDATE orcamentos
				SET status = 'REJEITADO',
				    observacoes = :observacoes
				WHERE id = :id
				""";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
					.addValue("observacoes", observacoes)
					.addValue("id", idOrcamento));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao rejeitar o orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void reabrirOrcamento(int idOrcamento, String status, String observacoes) {
		String sql = """
				UPDATE orcamentos
				SET status = :status,
				    aprovado_em = NULL,
				    observacoes = :observacoes
				WHERE id = :id
				""";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
					.addValue("status", status)
					.addValue("observacoes", observacoes)
					.addValue("id", idOrcamento));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao reabrir o orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Integer buscarVendaPorOrcamento(int idOrcamento) {
		try {
			return namedParameterJdbcTemplate.queryForObject(
					"SELECT id FROM vendas WHERE id_orcamento = :idOrcamento",
					new MapSqlParameterSource("idOrcamento", idOrcamento),
					Integer.class);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar a venda do orcamento.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public VendaResponse buscarVendaPorId(int idVenda) {
		String sql = "SELECT * FROM vendas WHERE id = :idVenda";
		try {
			VendaResponse venda = namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("idVenda", idVenda),
					vendaMapper);
			venda.setItens(listarItensVenda(idVenda));
			venda.setPagamentos(listarPagamentosVenda(idVenda));
			return venda;
		} catch (EmptyResultDataAccessException exception) {
			throw new DefaultErrorException("Venda nao encontrada.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar a venda.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<ContagemDinheiro> contagem() {
        return namedParameterJdbcTemplate.query(
                "SELECT tipo, centavos, quantidade FROM caixa_contagem ORDER BY tipo, centavos",
                (rs, n) -> new ContagemDinheiro(rs.getString("tipo"), rs.getInt("centavos"), rs.getInt("quantidade")));
    }

    public void salvarContagem(List<ContagemDinheiro> itens) {
        var params = itens.stream().map(i -> new MapSqlParameterSource("tipo", i.tipo())
                .addValue("centavos", i.centavos()).addValue("quantidade", i.quantidade()))
                .toArray(MapSqlParameterSource[]::new);
        namedParameterJdbcTemplate.batchUpdate(
                "UPDATE caixa_contagem SET quantidade=:quantidade WHERE tipo=:tipo AND centavos=:centavos", params);
    }

    public HistoricoCaixaResponse historicoCaixa(LocalDate dia) {
        var parametros = new MapSqlParameterSource("inicio", dia.atStartOfDay())
                .addValue("fim", dia.plusDays(1).atStartOfDay());
        var vendas = namedParameterJdbcTemplate.query("""
                SELECT id, codigo, data_venda, cliente_nome, forma_pagamento, total_geral
                FROM vendas
                WHERE status='FINALIZADA' AND data_venda >= :inicio AND data_venda < :fim
                ORDER BY data_venda DESC, id DESC
                """, parametros, (rs, linha) -> new HistoricoCaixaResponse.Venda(
                    rs.getInt("id"), rs.getString("codigo"), rs.getObject("data_venda", LocalDateTime.class),
                    rs.getString("cliente_nome"), rs.getString("forma_pagamento"), rs.getBigDecimal("total_geral"),
                    new java.util.ArrayList<>()));
        var itens = listarItensVendas(vendas.stream().map(HistoricoCaixaResponse.Venda::id).toList());
        for (var venda : vendas) {
            for (var item : itens.getOrDefault(venda.id(), List.of())) {
                venda.itens().add(new HistoricoCaixaResponse.Item(item.getDescricao(), item.getQuantidade()));
            }
        }
        var total = vendas.stream().map(HistoricoCaixaResponse.Venda::valor).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new HistoricoCaixaResponse(dia, total, vendas);
    }

    public Map<String, Object> listarVendasPorPagina(int limit, int page, String pesquisa, PeriodoListagem periodo) {
		String filtro = buildLikeFilter(pesquisa);
        String origem = """
                CASE WHEN vendas.id_ordem_servico IS NOT NULL OR EXISTS (
                    SELECT 1 FROM orcamentos o WHERE o.id=vendas.id_orcamento AND o.id_ordem_servico IS NOT NULL
                )
                     THEN 'OS' ELSE 'PDV' END
                """;
		String consulta = """
				FROM vendas
				WHERE (:pesquisa IS NULL
				       OR UPPER(COALESCE(codigo, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(cliente_nome, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(cliente_documento, '')) LIKE :pesquisa
				       OR (%s) LIKE :pesquisa
				       OR UPPER(COALESCE(status, '')) LIKE :pesquisa
				       OR UPPER(COALESCE(forma_pagamento, '')) LIKE :pesquisa)
				""".formatted(origem);
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("pesquisa", filtro)
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit);
        consulta += PeriodoListagem.filtro(periodo, "data_venda", params);
		try {
            String sql = "SELECT vendas.*, " + origem + " AS origem_listagem " + consulta
                    + OrdenacaoPagina.VENDAS.sql() + " LIMIT :limit OFFSET :offset";
			List<VendaResponse> lista = namedParameterJdbcTemplate.query(sql, params, (rs, linha) -> {
                VendaResponse venda = vendaMapper.mapRow(rs, linha);
                venda.setOrigem_tipo(rs.getString("origem_listagem"));
                return venda;
            });
			Map<Integer, List<OrcamentoItemResponse>> itensPorVenda = listarItensVendas(
					lista.stream().map(VendaResponse::getId).toList());
			lista.forEach(venda -> venda.setItens(itensPorVenda.getOrDefault(venda.getId(), Collections.emptyList())));
			Integer total = namedParameterJdbcTemplate.queryForObject("SELECT COUNT(id) " + consulta, params, Integer.class);
			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);
			return resultado;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao listar as vendas.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private Map<Integer, List<OrcamentoItemResponse>> listarItensVendas(List<Integer> idsVenda) {
		if (idsVenda == null || idsVenda.isEmpty()) {
			return Collections.emptyMap();
		}

		String sql = """
				SELECT id_venda, id, tipo_item, id_produto, codigo_servico, descricao, quantidade, valor_unitario,
				       percentual_desconto, valor_desconto, valor_total, 1 AS ordem, criado_em, atualizado_em
				FROM venda_itens
				WHERE id_venda IN (:idsVenda)
				ORDER BY id_venda ASC, id ASC
				""";
		Map<Integer, List<OrcamentoItemResponse>> itensPorVenda = new HashMap<>();
		namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("idsVenda", idsVenda), rs -> {
			int idVenda = rs.getInt("id_venda");
			OrcamentoItemResponse item = orcamentoItemMapper.mapRow(rs, rs.getRow());
			itensPorVenda.computeIfAbsent(idVenda, ignored -> new java.util.ArrayList<>()).add(item);
		});
		return itensPorVenda;
	}

	public List<OrcamentoItemResponse> listarItensVenda(int idVenda) {
		String sql = """
				SELECT id, tipo_item, id_produto, codigo_servico, descricao, quantidade, valor_unitario,
				       percentual_desconto, valor_desconto, valor_total, 1 AS ordem, criado_em, atualizado_em
				FROM venda_itens
				WHERE id_venda = :idVenda
				ORDER BY id ASC
				""";
		try {
			return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("idVenda", idVenda), orcamentoItemMapper);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar itens da venda.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void removerItensVenda(int idVenda) {
		String sql = "DELETE FROM venda_itens WHERE id_venda = :idVenda";
		namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource("idVenda", idVenda));
	}

	public void removerPagamentosVenda(int idVenda) {
		String sql = "DELETE FROM pagamentos WHERE id_venda = :idVenda";
		namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource("idVenda", idVenda));
	}

	public void atualizarVenda(int idVenda, String clienteNome, String clienteDocumento, String formaPagamento,
			BigDecimal subtotal, BigDecimal totalDesconto, BigDecimal totalAcrescimo,
			BigDecimal totalGeral, String observacoes) {
		String sql = """
				UPDATE vendas
				SET cliente_nome = :clienteNome,
				    cliente_documento = :clienteDocumento,
				    forma_pagamento = :formaPagamento,
				    subtotal = :subtotal,
				    total_desconto = :totalDesconto,
				    total_acrescimo = :totalAcrescimo,
				    total_geral = :totalGeral,
				    observacoes = :observacoes
				WHERE id = :idVenda
				""";
		namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
				.addValue("idVenda", idVenda)
				.addValue("clienteNome", clienteNome)
				.addValue("clienteDocumento", clienteDocumento)
				.addValue("formaPagamento", formaPagamento)
				.addValue("subtotal", subtotal)
				.addValue("totalDesconto", totalDesconto)
				.addValue("totalAcrescimo", totalAcrescimo)
				.addValue("totalGeral", totalGeral)
				.addValue("observacoes", observacoes));
	}

	public List<PagamentoResponse> listarPagamentosVenda(int idVenda) {
		String sql = "SELECT * FROM pagamentos WHERE id_venda = :idVenda ORDER BY data_pagamento ASC, id ASC";
		try {
			return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("idVenda", idVenda), pagamentoMapper);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar pagamentos da venda.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public boolean existePagamentoVenda(int idVenda) {
		String sql = "SELECT COUNT(id) FROM pagamentos WHERE id_venda = :idVenda";
		Integer total = namedParameterJdbcTemplate.queryForObject(sql, new MapSqlParameterSource("idVenda", idVenda), Integer.class);
		return total != null && total > 0;
	}

    // O fechamento e as vendas disputam a mesma chave única até o fim da transação.
    public boolean bloquearCaixa(LocalDate dia, int usuario, LocalDateTime agora) {
        var params = new MapSqlParameterSource("dia",dia).addValue("usuario",usuario).addValue("agora",agora);
        namedParameterJdbcTemplate.update("""
            INSERT INTO caixa_fechamentos(data_referencia,status,id_usuario_abertura,aberto_em)
            VALUES (:dia,'ABERTO',:usuario,:agora) ON DUPLICATE KEY UPDATE id=id
            """, params);
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
            "SELECT status='FECHADO' FROM caixa_fechamentos WHERE data_referencia=:dia FOR UPDATE",params,Boolean.class));
    }

    public boolean caixaFechado(LocalDate dia) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM caixa_fechamentos WHERE data_referencia=:dia AND status='FECHADO')",
            Map.of("dia",dia),Boolean.class));
    }

    public boolean reabrirCaixa(LocalDate dia, int usuario, LocalDateTime agora) {
        return namedParameterJdbcTemplate.update("""
            UPDATE caixa_fechamentos SET status='ABERTO', aberto_em=:agora, id_usuario_abertura=:usuario
            WHERE data_referencia=:dia AND status='FECHADO'
            """,Map.of("dia",dia,"agora",agora,"usuario",usuario)) == 1;
    }

    public void definirDataVenda(int id, LocalDateTime momento) {
        namedParameterJdbcTemplate.update("UPDATE vendas SET data_venda=:momento WHERE id=:id",
            Map.of("id",id,"momento",momento));
    }

    private static final String MOVIMENTOS_CAIXA = """
                    SELECT DATE(p.data_pagamento) AS dia, UPPER(COALESCE(NULLIF(TRIM(p.forma_pagamento), ''), 'NAO INFORMADO')) AS forma_pagamento, p.valor_pago, p.troco
                    FROM pagamentos p JOIN vendas v ON v.id=p.id_venda
                    WHERE v.status='FINALIZADA'
                    UNION ALL
                    SELECT DATE(v.data_venda) AS dia, UPPER(COALESCE(NULLIF(TRIM(v.forma_pagamento), ''), 'NAO INFORMADO')), v.total_geral, 0
                    FROM vendas v
                    WHERE v.status='FINALIZADA'
                      AND v.origem_tipo='PDV' AND COALESCE(v.forma_pagamento, '')<>'MULTIPLO'
                      AND NOT EXISTS (SELECT 1 FROM pagamentos p WHERE p.id_venda=v.id)
                    UNION ALL
                    SELECT DATE(p.data_pagamento) AS dia, UPPER(COALESCE(NULLIF(TRIM(p.forma_pagamento), ''), 'NAO INFORMADO')), p.valor_pago, p.troco
                    FROM ordem_servico_pagamentos p JOIN ordens_servico a ON a.id=p.id_ordem_servico
                    WHERE a.recebimento_estornado_em IS NULL
                    UNION ALL
                    SELECT DATE(a.data_fim) AS dia, UPPER(COALESCE(NULLIF(TRIM(a.forma_pagamento), ''), 'NAO INFORMADO')), a.total, 0
                    FROM ordens_servico a
                    WHERE a.status_atendimento IN (3,6)
                      AND UPPER(TRIM(a.forma_pagamento)) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO')
                      AND NOT EXISTS (SELECT 1 FROM ordem_servico_pagamentos p WHERE p.id_ordem_servico=a.id)
                """;

    public List<LocalDate> caixasPendentes(LocalDate hoje) {
        String sql = """
            SELECT dias.dia FROM (
                SELECT data_referencia dia FROM caixa_fechamentos WHERE status='ABERTO'
                UNION
                SELECT dia FROM (%s) movimentos
            ) dias
            WHERE dias.dia < :hoje AND NOT EXISTS (
                SELECT 1 FROM caixa_fechamentos f WHERE f.data_referencia=dias.dia AND f.status='FECHADO')
            ORDER BY dias.dia DESC
            """.formatted(MOVIMENTOS_CAIXA);
        return namedParameterJdbcTemplate.query(sql,Map.of("hoje",hoje),(rs,n)->rs.getObject(1,LocalDate.class));
    }

    public List<CaixaResumoPagamentoResponse> listarResumoCaixaDia(LocalDate dataReferencia) {
        String sql = """
                SELECT base.forma_pagamento,
                       SUM(base.valor_pago) AS valor_total,
                       SUM(base.valor_pago) AS valor_recebido,
                       SUM(base.valor_pago + base.troco) AS valor_entregue,
                       SUM(base.troco) AS valor_troco
                FROM (%s) base
                WHERE base.dia=:dataReferencia
                GROUP BY base.forma_pagamento
                ORDER BY base.forma_pagamento
                """.formatted(MOVIMENTOS_CAIXA);
        try {
            return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource("dataReferencia", dataReferencia), caixaResumoPagamentoMapper);
        } catch (DataAccessException exception) {
            throw new DefaultErrorException("Erro ao consultar resumo do caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

	public List<CaixaFechamentoResponse> listarFechamentosCaixa() {
		String sql = """
				SELECT id, data_referencia, fechado_em, valor_total, valor_informado, valor_quebra, observacoes
				FROM caixa_fechamentos
				WHERE status = 'FECHADO'
				ORDER BY data_referencia DESC, id DESC
				LIMIT 20
				""";
		try {
			List<CaixaFechamentoResponse> fechamentos = namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource(), caixaFechamentoMapper);
			for (CaixaFechamentoResponse fechamento : fechamentos) {
				fechamento.setItens(listarItensFechamentoCaixa(fechamento.getId()));
			}
			return fechamentos;
		} catch (DataAccessException exception) {
			return listarFechamentosCaixaLegado();
		}
	}

	private List<CaixaFechamentoResponse> listarFechamentosCaixaLegado() {
		String sql = """
				SELECT id,
				       data_referencia,
				       fechado_em,
				       valor_total,
				       valor_total AS valor_informado,
				       0.00 AS valor_quebra,
				       observacoes
				FROM caixa_fechamentos
				WHERE status = 'FECHADO'
				ORDER BY data_referencia DESC, id DESC
				LIMIT 20
				""";
		try {
			List<CaixaFechamentoResponse> fechamentos = namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource(), caixaFechamentoMapper);
			for (CaixaFechamentoResponse fechamento : fechamentos) {
				fechamento.setItens(listarItensFechamentoCaixa(fechamento.getId()));
			}
			return fechamentos;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar os fechamentos de caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public CaixaFechamentoResponse salvarFechamentoCaixa(LocalDate dataReferencia, BigDecimal valorTotal,
			BigDecimal valorInformado, BigDecimal valorQuebra, String observacoes, Integer idUsuarioFechamento) {
		String sql = """
				INSERT INTO caixa_fechamentos (
					data_referencia, status, fechado_em, valor_total, valor_informado, valor_quebra,
					observacoes, id_usuario_fechamento
				) VALUES (
					:dataReferencia, 'FECHADO', :fechadoEm, :valorTotal, :valorInformado, :valorQuebra,
					:observacoes, :idUsuarioFechamento
				)
				ON DUPLICATE KEY UPDATE
					id = LAST_INSERT_ID(id),
					status = 'FECHADO',
					fechado_em = :fechadoEm,
					valor_total = VALUES(valor_total),
					valor_informado = VALUES(valor_informado),
					valor_quebra = VALUES(valor_quebra),
					observacoes = VALUES(observacoes),
					id_usuario_fechamento = VALUES(id_usuario_fechamento)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("dataReferencia", dataReferencia)
                .addValue("fechadoEm",LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo")))
                .addValue("valorTotal", valorTotal)
				.addValue("valorInformado", valorInformado)
				.addValue("valorQuebra", valorQuebra)
				.addValue("observacoes", observacoes)
				.addValue("idUsuarioFechamento", idUsuarioFechamento);
		try {
			namedParameterJdbcTemplate.update(sql, params);
			return buscarFechamentoCaixaPorData(dataReferencia);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao fechar o caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public CaixaFechamentoResponse buscarFechamentoCaixaPorData(LocalDate dataReferencia) {
		String sql = """
				SELECT id, data_referencia, fechado_em, valor_total, valor_informado, valor_quebra, observacoes
				FROM caixa_fechamentos
				WHERE data_referencia = :dataReferencia
				""";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("dataReferencia", dataReferencia),
					caixaFechamentoMapper);
		} catch (EmptyResultDataAccessException exception) {
			throw new DefaultErrorException("Fechamento de caixa nao encontrado.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o fechamento de caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public CaixaFechamentoResponse buscarFechamentoCaixaPorId(int idCaixaFechamento) {
		String sql = """
				SELECT id, data_referencia, fechado_em, valor_total, valor_informado, valor_quebra, observacoes
				FROM caixa_fechamentos
				WHERE id = :idCaixaFechamento
				""";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("idCaixaFechamento", idCaixaFechamento),
					caixaFechamentoMapper);
		} catch (EmptyResultDataAccessException exception) {
			throw new DefaultErrorException("Fechamento de caixa nao encontrado.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o fechamento de caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void substituirItensFechamentoCaixa(int idCaixaFechamento, List<CaixaResumoPagamentoResponse> itens) {
		String deleteSql = "DELETE FROM caixa_fechamento_itens WHERE id_caixa_fechamento = :idCaixaFechamento";
		String insertSql = """
				INSERT INTO caixa_fechamento_itens (
					id_caixa_fechamento, forma_pagamento, valor_total, valor_troco, quantidade_lancamentos
				) VALUES (
					:idCaixaFechamento, :formaPagamento, :valorTotal, :valorTroco, 0
				)
				""";
		try {
			namedParameterJdbcTemplate.update(deleteSql, new MapSqlParameterSource("idCaixaFechamento", idCaixaFechamento));
			for (CaixaResumoPagamentoResponse item : itens) {
				BigDecimal valorTotal = item.getValor_recebido() == null ? BigDecimal.ZERO : item.getValor_recebido();
				if (valorTotal.compareTo(BigDecimal.ZERO) == 0 && (item.getValor_troco() == null || item.getValor_troco().signum() == 0)) {
					continue;
				}
				namedParameterJdbcTemplate.update(insertSql, new MapSqlParameterSource()
						.addValue("idCaixaFechamento", idCaixaFechamento)
						.addValue("formaPagamento", item.getForma_pagamento())
						.addValue("valorTotal", valorTotal)
                        .addValue("valorTroco", item.getValor_troco() == null ? BigDecimal.ZERO : item.getValor_troco()));
			}
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao registrar os itens do fechamento de caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<CaixaResumoPagamentoResponse> listarItensFechamentoCaixa(int idCaixaFechamento) {
		String sql = """
				SELECT forma_pagamento,
				       valor_total,
				       valor_total AS valor_recebido,
                       valor_total + valor_troco AS valor_entregue,
                       valor_troco
				FROM caixa_fechamento_itens
				WHERE id_caixa_fechamento = :idCaixaFechamento
				ORDER BY forma_pagamento ASC, id ASC
				""";
		try {
			return namedParameterJdbcTemplate.query(sql,
					new MapSqlParameterSource("idCaixaFechamento", idCaixaFechamento),
					caixaResumoPagamentoMapper);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar itens do fechamento de caixa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void registrarEventoOutbox(String aggregateType, long aggregateId, String eventType, Map<String, Object> payload) {
		String sql = """
				INSERT INTO outbox_eventos (
					aggregate_type, aggregate_id, event_type, payload, status, tentativas, disponivel_em
				) VALUES (
					:aggregateType, :aggregateId, :eventType, CAST(:payload AS JSON), 'PENDENTE', 0, NOW()
				)
				""";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
					.addValue("aggregateType", aggregateType)
					.addValue("aggregateId", aggregateId)
					.addValue("eventType", eventType)
					.addValue("payload", objectMapper.writeValueAsString(payload)));
		} catch (JsonProcessingException exception) {
			throw new DefaultErrorException("Erro ao serializar evento.", HttpStatus.INTERNAL_SERVER_ERROR);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao registrar evento na outbox.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<OutboxEventoDTO> listarEventosPendentes(int limite) {
		int limiteNormalizado = Math.max(1, limite);
		String sql = """
				SELECT id, aggregate_type, aggregate_id, event_type, CAST(payload AS CHAR) AS payload_json, tentativas, criado_em
				FROM outbox_eventos
				WHERE status = 'PENDENTE' AND disponivel_em <= NOW()
				ORDER BY id ASC
				LIMIT %d
				""";
		try {
			return namedParameterJdbcTemplate.query(sql.formatted(limiteNormalizado), (rs, rowNum) -> {
				try {
					return mapOutboxEvento(rs, rowNum);
				} catch (IOException e) {					
					e.printStackTrace();
					throw new DefaultErrorException("Erro ao consultar eventos pendentes.", HttpStatus.INTERNAL_SERVER_ERROR);
				}
			});
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar eventos pendentes.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void marcarEventoProcessado(long id) {
		String sql = """
				UPDATE outbox_eventos
				SET status = 'PROCESSADO',
				    tentativas = tentativas + 1,
				    processado_em = NOW(),
				    erro = NULL
				WHERE id = :id
				""";
		namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource("id", id));
	}

	public void registrarFalhaEvento(long id, String erro) {
		String sql = """
				UPDATE outbox_eventos
				SET tentativas = tentativas + 1,
				    erro = :erro,
				    disponivel_em = DATE_ADD(NOW(), INTERVAL 1 MINUTE)
				WHERE id = :id
				""";
		namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
				.addValue("id", id)
				.addValue("erro", erro));
	}

	private OutboxEventoDTO mapOutboxEvento(ResultSet rs, int rowNum) throws SQLException, IOException {
		try {
			return OutboxEventoDTO.builder()
					.id(rs.getLong("id"))
					.aggregateType(rs.getString("aggregate_type"))
					.aggregateId(rs.getLong("aggregate_id"))
					.eventType(rs.getString("event_type"))
					.payload(readPayloadNode(rs.getObject("payload_json")))
					.tentativas(rs.getInt("tentativas"))
					.criadoEm(getLocalDateTime(rs, "criado_em"))
					.build();
		} catch (JsonProcessingException exception) {
			throw new SQLException("Falha ao desserializar payload da outbox.", exception);
		}
	}

	private JsonNode readPayloadNode(Object payloadValue) throws IOException {
		if (payloadValue == null) {
			return objectMapper.createObjectNode();
		}
		if (payloadValue instanceof byte[] bytes) {
			return objectMapper.readTree(bytes);
		}
		if (payloadValue instanceof String payloadString) {
			return objectMapper.readTree(payloadString);
		}
		return objectMapper.valueToTree(payloadValue);
	}

	private LocalDateTime getLocalDateTime(ResultSet rs, String column) throws SQLException {
		return rs.getTimestamp(column) != null ? rs.getTimestamp(column).toLocalDateTime() : null;
	}

	private String normalizeOrigem(String origemTipo) {
		if (origemTipo == null) {
			return "";
		}
		return origemTipo.trim().toUpperCase();
	}

	private String buildLikeFilter(String pesquisa) {
		if (pesquisa == null || pesquisa.trim().isEmpty()) {
			return null;
		}
		return "%" + pesquisa.trim().toUpperCase() + "%";
	}

	private String normalizeOrigemFilter(String origemTipo) {
		String origemNormalizada = normalizeOrigem(origemTipo);
		return switch (origemNormalizada) {
		case "", "ATENDIMENTO", "MANUTENCAO", "AVULSO", "PDV", "LIVRE" -> origemNormalizada.isEmpty() ? null : origemNormalizada;
		default -> null;
		};
	}

    public void registrarTrocoPagamento(int idPagamento, BigDecimal troco) {
        namedParameterJdbcTemplate.update("UPDATE pagamentos SET troco = :troco WHERE id = :id",
                new MapSqlParameterSource("id", idPagamento).addValue("troco", troco));
    }
}
