package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import org.springframework.dao.DataAccessException;
import java.util.List;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ClienteRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private final RowMapper<ClienteResponse> clienteMapper = (rs, rowNum) -> ClienteResponse.builder()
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
			.criado_em(rs.getTimestamp("criado_em") != null ? rs.getTimestamp("criado_em").toLocalDateTime() : null)
			.atualizado_em(rs.getTimestamp("atualizado_em") != null ? rs.getTimestamp("atualizado_em").toLocalDateTime() : null)
			.build();

	public ClienteResponse buscarPorDocumentoNormalizado(String documentoNormalizado) {
		String sql = "SELECT * FROM clientes WHERE documento_normalizado = :documentoNormalizado";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("documentoNormalizado", documentoNormalizado), clienteMapper);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<ClienteResponse> buscarPorNome(String nome) {
		String sql = """
				SELECT *
				FROM clientes
				WHERE UPPER(nome) LIKE UPPER(:nome)
				ORDER BY
					CASE WHEN UPPER(nome) = UPPER(:nomeExato) THEN 0 ELSE 1 END,
					nome ASC,
					id ASC
				""";
		try {
			return namedParameterJdbcTemplate.query(sql, new MapSqlParameterSource()
					.addValue("nome", "%" + nome + "%")
					.addValue("nomeExato", nome), clienteMapper);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void salvarOuAtualizar(ClienteResponse cliente, String documentoNormalizado) {
		String sql = """
				INSERT INTO clientes (
					nome, documento, documento_normalizado, cep, endereco, numero, complemento, bairro, cidade, uf,
					telefone, celular, email, contato
				)
				VALUES (
					:nome, :documento, :documentoNormalizado, :cep, :endereco, :numero, :complemento, :bairro, :cidade, :uf,
					:telefone, :celular, :email, :contato
				)
				ON DUPLICATE KEY UPDATE
				    nome = VALUES(nome),
				    documento = VALUES(documento),
				    cep = VALUES(cep),
				    endereco = VALUES(endereco),
				    numero = VALUES(numero),
				    complemento = VALUES(complemento),
				    bairro = VALUES(bairro),
				    cidade = VALUES(cidade),
				    uf = VALUES(uf),
				    telefone = VALUES(telefone),
				    celular = VALUES(celular),
				    email = VALUES(email),
				    contato = VALUES(contato)
				""";
		try {
			namedParameterJdbcTemplate.update(sql, new MapSqlParameterSource()
					.addValue("nome", cliente.getNome())
					.addValue("documento", cliente.getDocumento())
					.addValue("documentoNormalizado", documentoNormalizado)
					.addValue("cep", cliente.getCep())
					.addValue("endereco", cliente.getEndereco())
					.addValue("numero", cliente.getNumero())
					.addValue("complemento", cliente.getComplemento())
					.addValue("bairro", cliente.getBairro())
					.addValue("cidade", cliente.getCidade())
					.addValue("uf", cliente.getUf())
					.addValue("telefone", cliente.getTelefone())
					.addValue("celular", cliente.getCelular())
					.addValue("email", cliente.getEmail())
					.addValue("contato", cliente.getContato()));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao salvar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}
