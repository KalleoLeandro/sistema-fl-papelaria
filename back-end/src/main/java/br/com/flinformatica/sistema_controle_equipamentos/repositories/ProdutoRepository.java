package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FichaProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OpcaoProduto;

import java.math.BigDecimal;
import java.sql.Timestamp;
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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ProdutoRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private final RowMapper<ProdutoResponse> produtoMapper = (rs, rowNum) -> ProdutoResponse.builder()
			.id(rs.getInt("codigo"))
			.codigo("%06d".formatted(rs.getInt("codigo")))
			.ncm(rs.getString("ncm"))
            .detalhes(new DetalhesProduto(rs.getString("categoria"), rs.getString("marca"),
                    rs.getString("fornecedor_principal"), rs.getString("codigo_ref"), rs.getString("cest")))
			.nome(rs.getString("nome"))
			.descricao(rs.getString("descricao"))
			.unidade_medida(rs.getString("unidade_medida"))
			.valor_venda(rs.getBigDecimal("valor_venda"))
			.estoque_atual(rs.getBigDecimal("estoque_atual"))
			.estoque_minimo(rs.getBigDecimal("estoque_minimo"))
			.ativo(rs.getBoolean("ativo"))
			.criado_em(toLocalDateTime(rs.getTimestamp("criado_em")))
			.atualizado_em(toLocalDateTime(rs.getTimestamp("atualizado_em")))
			.build();

	public void salvarCodigos(int id, List<String> codigos, String ncm) {
        var catalogo = new CodigosProduto(namedParameterJdbcTemplate);
        catalogo.bloquear();
        buscarPorId(id);
        catalogo.vincular(id, codigos, true);
        if (ncm != null) {
            namedParameterJdbcTemplate.update("UPDATE produtos SET ncm=:ncm WHERE codigo=:id",
                new MapSqlParameterSource("id", id).addValue("ncm", validarNcm(ncm)));
        }
    }

    static MapSqlParameterSource preencherDetalhes(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource params, DetalhesProduto dados, String texto) {
        var d = dados == null ? DetalhesProduto.VAZIO : dados;
        validarSelecao(jdbc, OpcaoProduto.CATEGORIA, d.categoria(), "categoria");
        validarSelecao(jdbc, OpcaoProduto.MARCA, d.marca(), "marca");
        validarSelecao(jdbc, null, d.fornecedorPrincipal(), "fornecedor principal");
        return params.addValue("categoria", d.categoria()).addValue("marca", d.marca())
                .addValue("fornecedorPrincipal", d.fornecedorPrincipal()).addValue("codigoRef", d.codigoRef())
                .addValue("cest", d.cest()).addValue("descricao", d.descricao(texto));
    }

    public void salvarFicha(int id, FichaProdutoRequest ficha) {
        salvarCodigos(id, ficha.codigosAdicionais(), ficha.ncm());
        var edicao = ficha.edicao();
        if (edicao != null) {
            var params = new MapSqlParameterSource("codigo", id)
                    .addValue("nome", edicao.nome().trim())
                    .addValue("unidade", edicao.unidade().trim())
                    .addValue("minimo", edicao.estoqueMinimo())
                    .addValue("ativo", edicao.ativo());
            boolean ajustar = edicao.estoqueAtual().compareTo(edicao.estoqueOriginal()) != 0;
            boolean precificar = edicao.valorVenda().compareTo(edicao.valorVendaOriginal()) != 0;
            var atual = namedParameterJdbcTemplate.queryForMap(
                    "SELECT estoque_atual, valor_venda FROM produtos WHERE codigo=:codigo FOR UPDATE", params);
            if ((ajustar && edicao.estoqueOriginal().compareTo((BigDecimal) atual.get("estoque_atual")) != 0)
                    || (precificar && edicao.valorVendaOriginal().compareTo((BigDecimal) atual.get("valor_venda")) != 0)) {
                throw new DefaultErrorException("O estoque ou preço mudou durante a edição. Recarregue o produto e confira os valores.", HttpStatus.CONFLICT);
            }
            namedParameterJdbcTemplate.update("""
                    UPDATE produtos SET nome=:nome, unidade_medida=:unidade, estoque_minimo=:minimo,
                        ativo=:ativo, valor_venda=COALESCE(:preco,valor_venda),
                        valor_custo=COALESCE(:custo,valor_custo),
                        estoque_atual=COALESCE(:saldo,estoque_atual)
                    WHERE codigo=:codigo
                    """, params.addValue("preco", precificar ? edicao.valorVenda() : null)
                               .addValue("custo", edicao.valorCusto())
                               .addValue("saldo", ajustar ? edicao.estoqueAtual() : null));
        }
        namedParameterJdbcTemplate.update("""
                UPDATE produtos SET categoria=:categoria, marca=:marca, fornecedor_principal=:fornecedorPrincipal,
                    codigo_ref=:codigoRef, cest=:cest, descricao=:descricao WHERE codigo=:id
                """, preencherDetalhes(namedParameterJdbcTemplate, new MapSqlParameterSource("id", id), ficha.detalhes(), ficha.complemento()));
    }

    /** Reúne os nomes já usados nos produtos e os incluídos pela tela. */
    private static String sqlOpcoes(OpcaoProduto tipo) {
        String coluna = tipo.name().toLowerCase(java.util.Locale.ROOT);
        return "(SELECT " + coluna + " AS nome FROM produtos WHERE " + coluna + " IS NOT NULL "
                + "UNION SELECT nome FROM produto_opcoes WHERE tipo=:tipo) opcoes";
    }

    public List<String> listarOpcoes(OpcaoProduto tipo) {
        return namedParameterJdbcTemplate.queryForList("SELECT nome FROM " + sqlOpcoes(tipo) + " ORDER BY nome",
                Map.of("tipo", tipo.name()), String.class);
    }

    private static final String FORNECEDORES = """
                (
                    SELECT COALESCE(NULLIF(TRIM(nome_fantasia),''),NULLIF(TRIM(razao_social),'')) AS nome
                    FROM fornecedores
                ) nomes
                """;

    public List<String> listarFornecedores() {
        return namedParameterJdbcTemplate.queryForList("SELECT DISTINCT nome FROM " + FORNECEDORES
                + " WHERE nome IS NOT NULL ORDER BY nome", Map.of(), String.class);
    }

    private static void validarSelecao(NamedParameterJdbcTemplate jdbc, OpcaoProduto tipo, String nome, String campo) {
        if (nome == null) return;
        var parametros = new MapSqlParameterSource("nome", nome);
        if (tipo != null) parametros.addValue("tipo", tipo.name());
        String origem = tipo == null ? FORNECEDORES : sqlOpcoes(tipo);
        if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM " + origem
                + " WHERE nome = :nome)", parametros, Boolean.class))) {
            throw new DefaultErrorException("Selecione uma opção cadastrada para " + campo + ".", HttpStatus.BAD_REQUEST);
        }
    }

    /** Devolve a grafia já cadastrada quando o nome difere apenas em maiúsculas ou acentos. */
    public String criarOpcao(OpcaoProduto tipo, String nome) {
        var params = Map.of("tipo", tipo.name(), "nome", nome);
        var existentes = namedParameterJdbcTemplate.queryForList(
                "SELECT nome FROM " + sqlOpcoes(tipo) + " WHERE nome=:nome", params, String.class);
        if (!existentes.isEmpty()) return existentes.getFirst();
        namedParameterJdbcTemplate.update(
                "INSERT IGNORE INTO produto_opcoes(tipo,nome) VALUES(:tipo,:nome)", params);
        return nome;
    }

    private String validarNcm(String ncm) {
        String valor = blankToNull(ncm);
        if (valor != null && !valor.matches("[0-9]{8}")) {
            throw new DefaultErrorException("NCM deve conter oito dígitos.", HttpStatus.BAD_REQUEST);
        }
        return valor;
    }

    public int cadastrar(CadastrarProdutoRequest request, Integer idUsuarioCriacao) {
        var catalogo = new CodigosProduto(namedParameterJdbcTemplate);
        catalogo.bloquear();
        catalogo.verificarPrincipal(request.getCodigo(), null);
		String sql = """
				INSERT INTO produtos (
				    id_usuario_criacao, ncm, nome, descricao, categoria, marca, fornecedor_principal, codigo_ref, cest, unidade_medida, valor_venda, valor_custo,
				    estoque_atual, estoque_minimo, ativo
				) VALUES (
				    :idUsuarioCriacao, :ncm, :nome, :descricao, :categoria, :marca, :fornecedorPrincipal, :codigoRef, :cest, :unidadeMedida, :valorVenda, :valorCusto,
				    :estoqueAtual, :estoqueMinimo, :ativo
				)
				""";
		KeyHolder keyHolder = new GeneratedKeyHolder();

		try {
			namedParameterJdbcTemplate.update(sql, buildParams(request).addValue("idUsuarioCriacao", idUsuarioCriacao)
                    .addValue("valorCusto", monetary(request.getValor_custo())), keyHolder, new String[] { "codigo" });
			int codigo = keyHolder.getKey().intValue();
            if (blankToNull(request.getCodigo()) != null) catalogo.vincular(codigo, List.of(request.getCodigo()), false);
            if (request.getCodigosAdicionais() != null) catalogo.vincular(codigo, request.getCodigosAdicionais(), false);
            return codigo;
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao cadastrar o produto.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Map<String, Object> listarPorPagina(int limit, int page, String pesquisa) {
        return listarPorPagina(limit, page, pesquisa, List.of());
    }

    public Map<String, Object> listarPorPagina(int limit, int page, String pesquisa, List<Integer> comImagem) {
        String filtro = pesquisa.isBlank() ? "" : """
                WHERE LOCATE(:pesquisa, nome) > 0 OR LOCATE(:pesquisa, LPAD(codigo,GREATEST(6,CHAR_LENGTH(codigo)),'0')) > 0
                   OR LOCATE(:pesquisa, descricao) > 0
                   OR LOCATE(:pesquisa, ncm) > 0
                   OR EXISTS (SELECT 1 FROM produto_codigos pc
                              WHERE pc.id_produto = produtos.codigo AND LOCATE(:pesquisa, pc.codigo) > 0)
                """;
		String sql = """
				SELECT codigo, ncm, nome, descricao, categoria, marca, fornecedor_principal, codigo_ref, cest, unidade_medida, valor_venda,
				       estoque_atual, estoque_minimo, ativo, criado_em, atualizado_em
				FROM produtos
				%s
				%s
				LIMIT :limit OFFSET :offset
				""".formatted(filtro, OrdenacaoPagina.PRODUTOS.sql());
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("comImagem", comImagem.isEmpty() ? List.of(-1) : comImagem)
				.addValue("pesquisa", pesquisa)
				.addValue("limit", limit)
				.addValue("offset", (page - 1) * limit);

		try {
			List<ProdutoResponse> lista = namedParameterJdbcTemplate.query(sql, params, produtoMapper);
			Integer total = namedParameterJdbcTemplate.queryForObject(
					"SELECT COUNT(codigo) FROM produtos " + filtro, params,
					Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);
			return resultado;
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao listar os produtos.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<ProdutoResponse> listarAtivos() {
		String sql = """
				SELECT codigo, ncm, nome, descricao, categoria, marca, fornecedor_principal, codigo_ref, cest, unidade_medida, valor_venda,
				       estoque_atual, estoque_minimo, ativo, criado_em, atualizado_em
				FROM produtos
				WHERE ativo = TRUE
				ORDER BY nome ASC, codigo ASC
				""";

		try {
			var produtos = namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource(), produtoMapper);
            var porCodigo = new HashMap<Integer, ProdutoResponse>();
            for (var produto : produtos) {
                produto.setCodigosAdicionais(new java.util.ArrayList<>());
                porCodigo.put(produto.getId(), produto);
            }
            namedParameterJdbcTemplate.query("""
                    SELECT pc.id_produto, pc.codigo FROM produto_codigos pc
                    JOIN produtos p ON p.codigo = pc.id_produto WHERE p.ativo = TRUE
                    """, Map.of(), (org.springframework.jdbc.core.RowCallbackHandler) rs -> {
                var produto = porCodigo.get(rs.getInt("id_produto"));
                if (produto != null) produto.getCodigosAdicionais().add(rs.getString("codigo"));
            });
            return produtos;
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao listar os produtos ativos.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<ProdutoResponse> listarEmFalta() {
		String sql = """
				SELECT codigo, ncm, nome, descricao, categoria, marca, fornecedor_principal, codigo_ref, cest, unidade_medida, valor_venda,
				       estoque_atual, estoque_minimo, ativo, criado_em, atualizado_em
				FROM produtos
				WHERE ativo = TRUE
				  AND estoque_atual < estoque_minimo
				ORDER BY (estoque_minimo - estoque_atual) DESC, nome ASC, codigo ASC
				""";

		try {
			return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource(), produtoMapper);
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao listar os produtos em falta.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public ProdutoResponse buscarPorId(int id) {
		String sql = """
				SELECT codigo, ncm, nome, descricao, categoria, marca, fornecedor_principal, codigo_ref, cest, unidade_medida, valor_venda,
				       valor_custo, estoque_atual, estoque_minimo, ativo, criado_em, atualizado_em
				FROM produtos
				WHERE codigo = :id
				""";

		try {
			var produto = namedParameterJdbcTemplate.queryForObject(sql, new MapSqlParameterSource("id", id), (rs, linha) -> {
                var encontrado = produtoMapper.mapRow(rs, linha);
                encontrado.setValor_custo(rs.getBigDecimal("valor_custo"));
                return encontrado;
            });
            produto.setCodigosAdicionais(namedParameterJdbcTemplate.queryForList(
                "SELECT codigo FROM produto_codigos WHERE id_produto=:id ORDER BY codigo", Map.of("id",id), String.class));
            return produto;
		} catch (EmptyResultDataAccessException exception) {
			throw new DefaultErrorException("Produto nao encontrado.", HttpStatus.NOT_FOUND);
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao buscar o produto.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizar(AtualizarProdutoRequest request) {
        var catalogo = new CodigosProduto(namedParameterJdbcTemplate);
        catalogo.bloquear();

		String sql = """
				UPDATE produtos
				SET ncm = COALESCE(:ncm, ncm),
				    nome = :nome,
				    descricao = :descricao,
                    categoria = IF(:alterarDetalhes, :categoria, categoria),
                    marca = IF(:alterarDetalhes, :marca, marca),
                    fornecedor_principal = IF(:alterarDetalhes, :fornecedorPrincipal, fornecedor_principal),
                    codigo_ref = IF(:alterarDetalhes, :codigoRef, codigo_ref),
                    cest = IF(:alterarDetalhes, :cest, cest),
				    unidade_medida = :unidadeMedida,
				    valor_venda = :valorVenda,
				    estoque_atual = :estoqueAtual,
				    estoque_minimo = :estoqueMinimo,
				    ativo = :ativo
				WHERE codigo = :id
				""";

		MapSqlParameterSource params = buildParams(request).addValue("id", request.getId());

		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao atualizar o produto.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void excluir(int id) {
		try {
			namedParameterJdbcTemplate.update(
					"DELETE FROM produtos WHERE codigo = :id",
					new MapSqlParameterSource("id", id));
		} catch (DataAccessException exception) {
			exception.printStackTrace();
			throw new DefaultErrorException("Erro ao excluir o produto.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private MapSqlParameterSource buildParams(CadastrarProdutoRequest request) {
		return preencherDetalhes(namedParameterJdbcTemplate, buildParamsInterno(request.getCodigo(), request.getNome(), request.getDescricao(), request.getUnidade_medida(),
				request.getValor_venda(), request.getEstoque_atual(), request.getEstoque_minimo(),
				request.getAtivo()), request.getDetalhes(), request.getDescricao())
                .addValue("alterarDetalhes", request.getDetalhes() != null).addValue("ncm", validarNcm(request.getNcm()));
	}

	private MapSqlParameterSource buildParams(AtualizarProdutoRequest request) {
		return preencherDetalhes(namedParameterJdbcTemplate, buildParamsInterno(request.getCodigo(), request.getNome(), request.getDescricao(), request.getUnidade_medida(),
				request.getValor_venda(), request.getEstoque_atual(), request.getEstoque_minimo(),
				request.getAtivo()), request.getDetalhes(), request.getDescricao())
                .addValue("alterarDetalhes", request.getDetalhes() != null).addValue("ncm", validarNcm(request.getNcm()));
	}

	private MapSqlParameterSource buildParamsInterno(
			String codigo,
			String nome,
			String descricao,
			String unidadeMedida,
			BigDecimal valorVenda,
			BigDecimal estoqueAtual,
			BigDecimal estoqueMinimo,
			Boolean ativo) {
		return new MapSqlParameterSource()
				.addValue("codigo", blankToNull(codigo))
				.addValue("nome", requiredName(nome))
				.addValue("descricao", blankToNull(descricao))
				.addValue("unidadeMedida", blankToDefault(unidadeMedida, "UN"))
				.addValue("valorVenda", monetary(valorVenda))
				.addValue("estoqueAtual", quantity(estoqueAtual))
				.addValue("estoqueMinimo", quantity(estoqueMinimo))
				.addValue("ativo", ativo == null ? Boolean.TRUE : ativo);
	}

	private BigDecimal monetary(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private BigDecimal quantity(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private String blankToNull(String value) {
		return value == null || value.trim().isEmpty() ? null : value.trim();
	}

	private String blankToDefault(String value, String defaultValue) {
		String normalized = blankToNull(value);
		return normalized == null ? defaultValue : normalized;
	}

	private String requiredName(String value) {
		String normalized = blankToNull(value);
		if (normalized == null) {
			throw new DefaultErrorException("Nome do produto e obrigatorio.", HttpStatus.BAD_REQUEST);
		}
		return normalized;
	}

	private java.time.LocalDateTime toLocalDateTime(Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toLocalDateTime();
	}
}

