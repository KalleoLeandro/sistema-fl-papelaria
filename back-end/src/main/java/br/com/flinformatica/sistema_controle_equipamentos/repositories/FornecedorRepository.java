package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import lombok.RequiredArgsConstructor;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
@Repository
@RequiredArgsConstructor
public class FornecedorRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private static final BeanPropertyRowMapper<Fornecedor> MAPPER = BeanPropertyRowMapper.newInstance(Fornecedor.class);

    public Map<String, Object> listar(int page, int limit, String pesquisa) {
        String where = " WHERE (razao_social LIKE :pesquisa OR nome_fantasia LIKE :pesquisa OR documento LIKE :documento)";
        var params = new MapSqlParameterSource("pesquisa", "%" + pesquisa + "%")
            .addValue("documento", "%" + pesquisa.toUpperCase(java.util.Locale.ROOT).replaceAll("[. /-]", "") + "%")
            .addValue("limit", limit).addValue("offset", (page - 1) * limit);
        List<Fornecedor> lista = jdbc.query("SELECT * FROM fornecedores" + where + OrdenacaoPagina.FORNECEDORES.sql() + " LIMIT :limit OFFSET :offset", params, MAPPER);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM fornecedores" + where, params, Long.class);
        return Map.of("lista", lista, "total", total == null ? 0 : total);
    }
    public Fornecedor buscarPorId(int id) {
        return jdbc.queryForObject("SELECT * FROM fornecedores WHERE id = :id", new MapSqlParameterSource("id", id), MAPPER);
    }
    public Fornecedor buscarPorDocumento(String documento) {
        return jdbc.queryForObject("SELECT * FROM fornecedores WHERE documento = :documento", new MapSqlParameterSource("documento", documento), MAPPER);
    }
    public int cadastrar(Fornecedor fornecedor) {
        var key = new GeneratedKeyHolder();
        jdbc.update("INSERT INTO fornecedores (tipo_pessoa, documento, nome_fantasia, razao_social, inscricao_estadual, inscricao_municipal, cep, endereco, numero, complemento, bairro, cidade, uf, telefone, celular, email, contato) VALUES (:tipo_pessoa, :documento, :nome_fantasia, :razao_social, :inscricao_estadual, :inscricao_municipal, :cep, :endereco, :numero, :complemento, :bairro, :cidade, :uf, :telefone, :celular, :email, :contato)",
            new BeanPropertySqlParameterSource(fornecedor), key, new String[] { "id" });
        return java.util.Objects.requireNonNull(key.getKey()).intValue();
    }
    public void atualizar(Fornecedor fornecedor) {
        jdbc.update("UPDATE fornecedores SET tipo_pessoa = :tipo_pessoa, documento = :documento, nome_fantasia = :nome_fantasia, razao_social = :razao_social, inscricao_estadual = :inscricao_estadual, inscricao_municipal = :inscricao_municipal, cep = :cep, endereco = :endereco, numero = :numero, complemento = :complemento, bairro = :bairro, cidade = :cidade, uf = :uf, telefone = :telefone, celular = :celular, email = :email, contato = :contato WHERE id = :id", new BeanPropertySqlParameterSource(fornecedor));
    }
}
