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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class AvulsoRepository {
	
	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	
	final RowMapper<AvulsoResponse> historicoMapper = (rs, rowNum) ->
	AvulsoResponse.builder()
        .id(rs.getInt("id"))
        .nome_cliente(rs.getString("nome_cliente"))
        .tipo_pessoa(rs.getString("tipo_pessoa"))
        .cpf_cnpj(rs.getString("cpf_cnpj"))
        .data_inicio(rs.getTimestamp("data_inicio") != null ? 
            rs.getTimestamp("data_inicio").toLocalDateTime() : null)
        .data_fim(rs.getTimestamp("data_fim") != null ? 
            rs.getTimestamp("data_fim").toLocalDateTime() : null)
        .executor(rs.getString("executor"))
        .descricao(rs.getString("descricao"))
        .valor_servico(rs.getDouble("valor_servico"))
        .build();

	
	public int cadastrar(CadastrarAvulsoRequest request) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = "INSERT INTO avulsos(nome_cliente, tipo_pessoa, cpf_cnpj, data_inicio, data_fim, executor, descricao, valor_servico) values(:nome_cliente, :tipo_pessoa, :cpf_cnpj, :data_inicio, :data_fim, :executor, :descricao, :valor_servico)";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("nome_cliente", request.getNome_cliente())
				.addValue("tipo_pessoa", request.getTipo_pessoa())
				.addValue("cpf_cnpj", request.getCpf_cnpj())
				.addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim())
				.addValue("executor", request.getExecutor())
				.addValue("descricao", request.getDescricao())
				.addValue("valor_servico", request.getValor_servico());
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	
	public Map<String, Object> listarPorPagina(Integer limit, Integer page) {
		String sqlList = "SELECT * FROM avulsos ORDER BY data_inicio ASC LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", limit).addValue("offset",
				(page - 1) * limit);

		try {
			List<AvulsoResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, historicoMapper);

			String sqlCount = "SELECT COUNT(id) FROM avulsos";
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, new MapSqlParameterSource(),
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
	
	public Map<String, Object> listarPorAtributoEPagina(Integer limit, Integer page, String pesquisa) {
		String sqlList = 
			    "SELECT * FROM avulsos " +
			    "WHERE 1=1 " +
			    "AND ( " +
			    "    nome_cliente LIKE CONCAT('%', :pesquisa, '%') " +
			    " OR cpf_cnpj LIKE CONCAT('%', :pesquisa, '%') " +
			    " OR executor LIKE CONCAT('%', :pesquisa, '%') " +
			    " OR DATE_FORMAT(data_inicio,'%d/%m/%Y') LIKE CONCAT('%', :pesquisa, '%') " +
			    ") " +
			    "ORDER BY data_inicio ASC LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", limit).addValue("offset",
				(page - 1) * limit)
				.addValue("pesquisa", pesquisa);

		try {
			List<AvulsoResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, historicoMapper);

			String sqlCount = "SELECT COUNT(id) FROM avulsos";
			Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, new MapSqlParameterSource(),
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
	
	
	public AvulsoResponse buscarPorId(int id) {
		String sql = "SELECT * FROM avulsos WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
		try {
			return namedParameterJdbcTemplate.<AvulsoResponse>queryForObject(sql, params, historicoMapper);

		} catch (EmptyResultDataAccessException e) {
			throw new DefaultErrorException("Nenhum histórico encontrado.", HttpStatus.NO_CONTENT);
		} catch (DataAccessException e) {
			throw new DefaultErrorException("Erro ao consultar o histórico na base de dados.",
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
	
	
	public void atualizar(AtualizarAvulsoRequest request) {
		String sql = "UPDATE avulsos set nome_cliente = :nome_cliente, tipo_pessoa = :tipo_pessoa, cpf_cnpj = :cpf_cnpj, data_inicio = :data_inicio, data_fim = :data_fim,"
				+ " executor = :executor, descricao = :descricao, valor_servico = :valor_servico WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("nome_cliente", request.getNome_cliente())
				.addValue("tipo_pessoa", request.getTipo_pessoa())
				.addValue("cpf_cnpj", request.getCpf_cnpj())
				.addValue("data_inicio", request.getData_inicio())
				.addValue("data_fim", request.getData_fim())
				.addValue("executor", request.getExecutor())
				.addValue("descricao", request.getDescricao())
				.addValue("valor_servico", request.getValor_servico())
				.addValue("id", request.getId());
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

}
