package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.RowMapper;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class EmpresaRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	final RowMapper<EmpresaResponse> empresaMapper = (rs, rowNum) -> EmpresaResponse.builder().id(rs.getInt("id"))
			.nome(rs.getString("nome")).cnpj(rs.getString("cnpj")).inscricao(rs.getString("inscricao"))
			.infraestrutura(rs.getString("infraestrutura")).build();

	
	public int cadastrar(CadastrarEmpresaRequest request) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		String sql = "INSERT INTO empresas(nome, cnpj, inscricao) values(:nome, :cnpj, :inscricao)";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("nome", request.getNome())
				.addValue("cnpj", request.getCnpj()).addValue("inscricao", request.getInscricao());
		try {
			namedParameterJdbcTemplate.update(sql, params, keyHolder, new String[] { "id" });
			return keyHolder.getKey().intValue();		
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	
	public Map<String, Object> listarPorPagina(Integer limit, Integer page) {
		String sqlList = "SELECT * FROM empresas ORDER BY nome ASC LIMIT :limit OFFSET :offset";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", limit).addValue("offset",
				(page - 1) * limit);

		try {
			List<EmpresaResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, empresaMapper);

			String sqlCount = "SELECT COUNT(id) FROM empresas";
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

	
	public void atualizar(AtualizarEmpresaRequest request) {
		String sql = "UPDATE empresas set nome = :nome, cnpj = :cnpj, inscricao = :inscricao WHERE id = :id";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("nome", request.getNome())
				.addValue("cnpj", request.getCnpj()).addValue("inscricao", request.getInscricao())
				.addValue("id", request.getId());
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	
	public EmpresaResponse buscarPorId(int id) {
		String sql = "SELECT * FROM empresas WHERE id = :id";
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
	
	
	public void salvarInfraEstrutura(String texto, int id) {
		String sql = "UPDATE empresas set infraestrutura = :texto";
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("texto", texto).addValue("id", id);
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome) {
	    String sqlList = """
	        SELECT * FROM empresas 
	        WHERE LOWER(nome) LIKE LOWER(:nome)
	        ORDER BY nome ASC 
	        LIMIT :limit OFFSET :offset
	    """;

	    MapSqlParameterSource params = new MapSqlParameterSource()
	            .addValue("nome", "%" + nome + "%")
	            .addValue("limit", limit)
	            .addValue("offset", (page - 1) * limit);

	    try {
	        List<EmpresaResponse> lista = namedParameterJdbcTemplate.query(sqlList, params, empresaMapper);

	        String sqlCount = """
	            SELECT COUNT(id) 
	            FROM empresas 
	            WHERE LOWER(nome) LIKE LOWER(:nome)
	        """;

	        MapSqlParameterSource countParams = new MapSqlParameterSource()
	                .addValue("nome", nome + "%");

	        Integer total = namedParameterJdbcTemplate.queryForObject(sqlCount, countParams, Integer.class);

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
