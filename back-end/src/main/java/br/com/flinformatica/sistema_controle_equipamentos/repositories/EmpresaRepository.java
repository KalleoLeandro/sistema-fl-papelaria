package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.RowMapper;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class EmpresaRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public boolean existePorCodigo(int codigo) {
        return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM empresas WHERE id = :id)",
                new MapSqlParameterSource("id", codigo), Boolean.class));
    }

	public int salvarOuAtualizarClienteAvulso(CadastrarAvulsoRequest request, Integer idUsuarioCriacao) {
		String documento = request.getCpf_cnpj() == null ? "" : request.getCpf_cnpj().replaceAll("\\D", "");
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_usuario_criacao", idUsuarioCriacao)
				.addValue("nome_fantasia", request.getNome_cliente())
				.addValue("razao_social", request.getRazao_social())
				.addValue("cnpj", request.getCpf_cnpj()).addValue("ie", request.getIe())
				.addValue("cep", request.getCep()).addValue("endereco", request.getEndereco())
				.addValue("numero", request.getNumero()).addValue("complemento", request.getComplemento())
				.addValue("bairro", request.getBairro()).addValue("cidade", request.getCidade())
				.addValue("uf", request.getUf()).addValue("telefone", request.getTelefone())
				.addValue("celular", request.getCelular()).addValue("email", request.getEmail())
				.addValue("contato", request.getContato()).addValue("documento", documento);
		namedParameterJdbcTemplate.update("""
				INSERT INTO empresas (id_usuario_criacao, nome_fantasia, razao_social, cnpj, ie, possui_contrato,
				cep, endereco, numero, complemento, bairro, cidade, uf, telefone, celular, email, contato)
				VALUES (:id_usuario_criacao, UPPER(:nome_fantasia), UPPER(:razao_social), :cnpj, :ie, FALSE,
				:cep, :endereco, :numero, :complemento, :bairro, :cidade, :uf, :telefone, :celular, :email, :contato)
				ON DUPLICATE KEY UPDATE
				id=id
				""", params);
		return namedParameterJdbcTemplate.queryForObject(
				"SELECT id FROM empresas WHERE cnpj_normalizado = :documento",
				params, Integer.class);
	}

	final RowMapper<EmpresaResponse> empresaMapper = (rs, rowNum) -> EmpresaResponse.builder().id(rs.getInt("id"))
			.tipo_pessoa(rs.getString("tipo_pessoa"))
			.nome_fantasia(rs.getString("nome_fantasia"))
			.razao_social(rs.getString("razao_social"))
			.cnpj(rs.getString("cnpj")).inscricao(rs.getString("inscricao"))
			.possui_contrato(rs.getBoolean("possui_contrato"))
			.data_inicio(
					rs.getTimestamp("data_inicio") != null ? rs.getTimestamp("data_inicio").toLocalDateTime() : null)
			.data_fim(rs.getTimestamp("data_fim") != null ? rs.getTimestamp("data_fim").toLocalDateTime() : null)			
			.cep(rs.getString("cep")).endereco(rs.getString("endereco"))
			.numero(rs.getInt("numero")).complemento(rs.getString("complemento")).bairro(rs.getString("bairro"))
			.cidade(rs.getString("cidade")).uf(rs.getString("uf")).telefone(rs.getString("telefone"))
			.celular(rs.getString("celular")).email(rs.getString("email")).contato(rs.getString("contato"))
			.infraestrutura(rs.getString("infraestrutura"))
			.build();

	final RowMapper<ClienteResponse> clienteParceiroMapper = (rs, rowNum) -> ClienteResponse.builder()
			.id(rs.getInt("id"))
			.nome(rs.getString("nome"))
			.documento(rs.getString("documento"))
			.cep(rs.getString("cep"))
			.endereco(rs.getString("endereco"))
			.numero((Integer) rs.getObject("numero"))
			.complemento(rs.getString("complemento"))
			.bairro(rs.getString("bairro"))
			.cidade(rs.getString("cidade"))
			.uf(rs.getString("uf"))
			.telefone(rs.getString("telefone"))
			.celular(rs.getString("celular"))
			.email(rs.getString("email"))
			.contato(rs.getString("contato"))
			.build();

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 * @return resultado da operacao.
	 */
	public int cadastrar(CadastrarEmpresaRequest request, Integer idUsuarioCriacao) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = "INSERT INTO empresas(id_usuario_criacao, nome_fantasia, razao_social,cnpj, inscricao, possui_contrato, data_inicio, data_fim, "
				+ " cep, endereco, numero, complemento, bairro, cidade, uf, telefone, celular, email, contato)"
				+ " values(:id_usuario_criacao, :nome_fantasia, :razao_social, :cnpj, :inscricao, :possui_contrato, :data_inicio, :data_fim,"
				+ " :cep, :endereco, :numero, :complemento, :bairro, :cidade, :uf, :telefone, :celular, :email, :contato)";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_usuario_criacao", idUsuarioCriacao)
				.addValue("nome_fantasia", request.getNome_fantasia())
				.addValue("razao_social", request.getRazao_social())				
				.addValue("cnpj", request.getCnpj()).addValue("inscricao", request.getInscricao())
				.addValue("possui_contrato", Boolean.TRUE.equals(request.getPossui_contrato()))
				.addValue("data_inicio", request.getData_inicio()).addValue("data_fim", request.getData_fim())
				.addValue("cep", request.getCep()).addValue("endereco", request.getEndereco())
				.addValue("numero", request.getNumero()).addValue("complemento", request.getComplemento())
				.addValue("bairro", request.getBairro()).addValue("cidade", request.getCidade())
				.addValue("uf", request.getUf()).addValue("telefone", request.getTelefone())
				.addValue("celular", request.getCelular()).addValue("contato", request.getContato())
				.addValue("email", request.getEmail());
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DuplicateKeyException e) {
			throw new DefaultErrorException("CPF ou CNPJ já cadastrado.", HttpStatus.CONFLICT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo listarPorPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> listarPorPagina(Integer limit, Integer page) {
		String sqlList = "SELECT * FROM (" + consultaClientesUnificados() + ") unificados" + OrdenacaoPagina.CLIENTES.sql() + " LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", limit).addValue("offset",
				(page - 1) * limit);

		try {
			List<EmpresaResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, empresaMapper);

			String sqlCount = "SELECT (SELECT COUNT(id) FROM empresas) + (SELECT COUNT(id) FROM clientes)";
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, new MapSqlParameterSource(),
					Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);

			return resultado;

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhuma empresa encontrada.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {			
			throw new DefaultErrorException("Erro ao consultar as empresas na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	public void atualizar(AtualizarEmpresaRequest request) {
		String sql = "UPDATE empresas set nome_fantasia = :nome_fantasia, razao_social = :razao_social, cnpj = :cnpj, inscricao = :inscricao, possui_contrato = :possui_contrato, data_inicio = :data_inicio, data_fim = :data_fim,"
				+ " cep = :cep, endereco = :endereco, numero = :numero, complemento = :complemento, bairro = :bairro, cidade = :cidade, uf = :uf,"
				+ " telefone = :telefone, celular = :celular, email = :email, contato = :contato WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("nome_fantasia", request.getNome_fantasia())
				.addValue("razao_social", request.getRazao_social())
				.addValue("cnpj", request.getCnpj()).addValue("inscricao", request.getInscricao())
				.addValue("possui_contrato", Boolean.TRUE.equals(request.getPossui_contrato()))
				.addValue("data_inicio", request.getData_inicio()).addValue("data_fim", request.getData_fim())
				.addValue("cep", request.getCep()).addValue("endereco", request.getEndereco())
				.addValue("numero", request.getNumero()).addValue("complemento", request.getComplemento())
				.addValue("bairro", request.getBairro()).addValue("cidade", request.getCidade())
				.addValue("uf", request.getUf()).addValue("telefone", request.getTelefone())
				.addValue("celular", request.getCelular()).addValue("contato", request.getContato())
				.addValue("email", request.getEmail())
				.addValue("id", request.getId());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	public EmpresaResponse buscarPorId(int id) {
		String sql = "SELECT e.*, 'j' AS tipo_pessoa FROM empresas e WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			return namedParameterJdbcTemplate.<EmpresaResponse>queryForObject(sql, params, empresaMapper);

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhuma empresa encontrada.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar as empresas na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	/**
	 * Executa o metodo salvarInfraEstrutura.
	 * @param texto valor do parametro texto.
	 * @param id valor do parametro id.
	 */
	public void salvarInfraEstrutura(String texto, int id) {
		String sql = "UPDATE empresas set infraestrutura = :texto where id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("texto", texto).addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Map<String, Object> buscarRelatorioPeriodoClientes(int id, boolean pessoaFisica, LocalDate dataInicial, LocalDate dataFinal) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id_empresa", id)
				.addValue("data_inicial", dataInicial.atStartOfDay())
				.addValue("data_final_exclusiva", dataFinal.plusDays(1).atStartOfDay());

		String camposComuns = "id, data_inicio, data_fim, tipo_atendimento, status_atendimento, executores, descricao, observacoes, motivo_cancelamento";
		List<Map<String, Object>> chamados = pessoaFisica ? List.of() : namedParameterJdbcTemplate.queryForList(
				"SELECT " + camposComuns + ", solicitante, valor_servico FROM chamados "
				+ "WHERE id_empresa = :id_empresa AND data_inicio >= :data_inicial AND data_inicio < :data_final_exclusiva ORDER BY data_inicio, id", params);
		List<Map<String, Object>> manutencoes = pessoaFisica ? List.of() : namedParameterJdbcTemplate.queryForList(
				"SELECT m." + camposComuns.replace(", ", ", m.") + ", m.tipo_servico, m.valor_servico, e.nome_maquina AS equipamento, e.setor "
				+ "FROM manutencao m INNER JOIN equipamentos e ON e.id = m.id_equipamento "
				+ "WHERE e.id_empresa = :id_empresa AND m.data_inicio >= :data_inicial AND m.data_inicio < :data_final_exclusiva ORDER BY m.data_inicio, m.id", params);
		List<Map<String, Object>> ordensServico = namedParameterJdbcTemplate.queryForList(
				"SELECT " + camposComuns + ", forma_pagamento, deslocamento, valor_deslocamento, total FROM ordens_servico "
				+ "WHERE " + (pessoaFisica ? "id_cliente" : "id_empresa") + " = :id_empresa "
				+ "AND data_inicio >= :data_inicial AND data_inicio < :data_final_exclusiva ORDER BY data_inicio, id", params);

		Map<String, Object> resultado = new HashMap<>();
		resultado.put("chamados", chamados);
		resultado.put("manutencoes", manutencoes);
		resultado.put("ordensServico", ordensServico);
		return resultado;
	}

	/**
	 * Executa o metodo listarPorPaginaENome.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param nome valor do parametro nome.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome) {
		String sqlList = "SELECT * FROM (" + consultaClientesUnificados()
				+ ") clientes_unificados WHERE LOWER(nome_fantasia) LIKE LOWER(:nome_fantasia) "
				+ "OR LOWER(razao_social) LIKE LOWER(:nome_fantasia) "
				+ "OR LOWER(COALESCE(cnpj, '')) LIKE LOWER(:nome_fantasia) "
				+ OrdenacaoPagina.CLIENTES.sql() + " LIMIT :limit OFFSET :offset";

		MapSqlParameterSource params = new MapSqlParameterSource().addValue("nome_fantasia", "%" + nome + "%")
				.addValue("limit", limit).addValue("offset", (page - 1) * limit);

		try {
			List<EmpresaResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, empresaMapper);

			String sqlCount = "SELECT COUNT(*) FROM (" + consultaClientesUnificados()
					+ ") clientes_unificados WHERE LOWER(nome_fantasia) LIKE LOWER(:nome_fantasia) "
					+ "OR LOWER(razao_social) LIKE LOWER(:nome_fantasia) "
					+ "OR LOWER(COALESCE(cnpj, '')) LIKE LOWER(:nome_fantasia)";

			MapSqlParameterSource countParams = new MapSqlParameterSource().addValue("nome_fantasia", "%" + nome + "%");

			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, countParams, Integer.class);

			Map<String, Object> resultado = new HashMap<>();
			resultado.put("lista", lista);
			resultado.put("total", total);

			return resultado;

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhuma empresa encontrada.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao consultar as empresas na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public Map<String, Object> listarContratos(int limit, int page, boolean encerrados, boolean ambos, String nome) {
		if (limit < 1 || limit > 50 || page < 1) {
			throw new DefaultErrorException("Parâmetros de paginação inválidos.", HttpStatus.BAD_REQUEST);
		}

		LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
		String filtro = """
				FROM empresas WHERE possui_contrato = TRUE
				AND (LOWER(nome_fantasia) LIKE LOWER(:nome)
				     OR LOWER(razao_social) LIKE LOWER(:nome)
				     OR COALESCE(cnpj, '') LIKE :nome)
				""";
		String ativos = "(data_inicio IS NULL OR data_inicio < :amanha) AND (data_fim IS NULL OR data_fim >= :hoje)";
		String expirados = "data_fim < :hoje";
		String situacao = ambos ? "((" + ativos + ") OR " + expirados + ")" : encerrados ? expirados : ativos;
		filtro += " AND " + situacao;
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("nome", "%" + nome.strip() + "%")
				.addValue("hoje", hoje).addValue("amanha", hoje.plusDays(1))
				.addValue("limit", limit).addValue("offset", ((long) page - 1) * limit);

		List<EmpresaResponse> lista = namedParameterJdbcTemplate.query(
				"SELECT empresas.*, 'j' AS tipo_pessoa " + filtro + OrdenacaoPagina.CONTRATOS.sql() + " LIMIT :limit OFFSET :offset",
				params, empresaMapper);
		Long total = namedParameterJdbcTemplate.queryForObject("SELECT COUNT(*) " + filtro, params, Long.class);
		return Map.of("lista", lista, "total", total);
	}

	private String consultaClientesUnificados() {
		return """
				SELECT e.id, 'j' AS tipo_pessoa, e.nome_fantasia, e.razao_social, e.cnpj, e.inscricao,
				       e.infraestrutura, e.possui_contrato, e.data_inicio, e.data_fim, e.cep, e.endereco,
				       e.numero, e.complemento, e.bairro, e.cidade, e.uf, e.telefone, e.celular, e.email, e.contato
				FROM empresas e
				UNION ALL
				SELECT c.id, 'f' AS tipo_pessoa, c.nome AS nome_fantasia, c.nome AS razao_social,
				       c.documento AS cnpj, NULL AS inscricao, NULL AS infraestrutura, FALSE AS possui_contrato,
				       NULL AS data_inicio, NULL AS data_fim, c.cep, c.endereco, c.numero, c.complemento,
				       c.bairro, c.cidade, c.uf, c.telefone, c.celular, c.email, c.contato
				FROM clientes c
				""";
	}

	/**
	 * Executa o metodo excluir.
	 * @param id valor do parametro id.
	 */
	public void excluir(Integer id) {
		String sql = "DELETE FROM empresas WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao excluir o dado na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

}

