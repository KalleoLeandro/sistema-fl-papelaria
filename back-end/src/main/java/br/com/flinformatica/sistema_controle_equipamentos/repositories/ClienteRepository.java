package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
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
			.razao_social(rs.getString("razao_social"))
			.ie(rs.getString("ie"))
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
		String sql = """
				SELECT c.*, NULL AS razao_social, NULL AS ie
				FROM clientes c
				WHERE c.documento_normalizado = :documentoNormalizado
				""";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("documentoNormalizado", documentoNormalizado), clienteMapper);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public ClienteResponse buscarEmpresaPorDocumentoNormalizado(String documentoNormalizado) {
		String sql = """
				SELECT -e.id AS id, e.nome_fantasia AS nome, e.razao_social, e.ie,
				       e.cnpj AS documento, e.cep, e.endereco, e.numero, e.complemento,
				       e.bairro, e.cidade, e.uf, e.telefone, e.celular, e.email, e.contato,
				       e.data_inicio AS criado_em, NULL AS atualizado_em
				FROM empresas e
				WHERE e.cnpj_normalizado = :documentoNormalizado
				""";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("documentoNormalizado", documentoNormalizado), clienteMapper);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar a empresa.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public boolean existeDocumentoCadastrado(String documentoNormalizado) {
		if (documentoNormalizado == null || documentoNormalizado.isBlank()) {
			return false;
		}
		String sql = """
				SELECT EXISTS (
				    SELECT 1 FROM clientes WHERE documento_normalizado = :documento
				    UNION ALL
				    SELECT 1 FROM empresas WHERE cnpj_normalizado = :documento
				)
				""";
		return Boolean.TRUE.equals(namedParameterJdbcTemplate.queryForObject(sql,
				new MapSqlParameterSource("documento", documentoNormalizado), Boolean.class));
	}

	public ClienteResponse buscarPorId(int id) {
		String sql = """
				SELECT c.*, NULL AS razao_social, NULL AS ie
				FROM clientes c
				WHERE c.id = :id
				""";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql, new MapSqlParameterSource("id", id), clienteMapper);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao consultar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public List<ClienteResponse> buscarPorNome(String nome) {
		String sql = """
				SELECT resultado.*
				FROM (
					SELECT c.id,
					       c.nome,
					       c.documento,
					       c.documento_normalizado,
					       c.cep,
					       c.endereco,
					       c.numero,
					       c.complemento,
					       c.bairro,
					       c.cidade,
					       c.uf,
					       c.telefone,
					       c.celular,
					       c.email,
					       c.contato,
					       c.criado_em,
					       c.atualizado_em,
					       NULL AS razao_social,
					       NULL AS ie
					FROM clientes c
					WHERE UPPER(c.nome) LIKE UPPER(:nome)

					UNION ALL

					SELECT -e.id AS id,
					       e.nome_fantasia AS nome,
					       e.cnpj AS documento,
					       REPLACE(REPLACE(REPLACE(e.cnpj, '.', ''), '/', ''), '-', '') AS documento_normalizado,
					       e.cep,
					       e.endereco,
					       e.numero,
					       e.complemento,
					       e.bairro,
					       e.cidade,
					       e.uf,
					       e.telefone,
					       e.celular,
					       e.email,
					       e.contato,
					       e.data_inicio AS criado_em,
					       NULL AS atualizado_em,
					       e.razao_social,
					       e.ie
					FROM empresas e
					WHERE (UPPER(e.nome_fantasia) LIKE UPPER(:nome)
					       OR UPPER(e.razao_social) LIKE UPPER(:nome))
					  AND NOT EXISTS (
					      SELECT 1
					      FROM clientes c
					      WHERE c.documento_normalizado =
					            REPLACE(REPLACE(REPLACE(e.cnpj, '.', ''), '/', ''), '-', '')
					  )
				) resultado
				ORDER BY
					CASE WHEN UPPER(resultado.nome) = UPPER(:nomeExato) THEN 0 ELSE 1 END,
					resultado.nome ASC,
					resultado.id ASC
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
				    nome = VALUES(nome), documento = VALUES(documento), cep = VALUES(cep),
				    endereco = VALUES(endereco), numero = VALUES(numero), complemento = VALUES(complemento),
				    bairro = VALUES(bairro), cidade = VALUES(cidade), uf = VALUES(uf),
				    telefone = VALUES(telefone), celular = VALUES(celular), email = VALUES(email),
				    contato = VALUES(contato)
				""";
		executarCadastro(sql, cliente, documentoNormalizado);
	}

	public void cadastrar(ClienteResponse cliente, String documentoNormalizado) {
		String sql = """
				INSERT INTO clientes (
					nome, documento, documento_normalizado, cep, endereco, numero, complemento, bairro, cidade, uf,
					telefone, celular, email, contato
				)
				VALUES (
					:nome, :documento, :documentoNormalizado, :cep, :endereco, :numero, :complemento, :bairro, :cidade, :uf,
					:telefone, :celular, :email, :contato
				)
				""";
		executarCadastro(sql, cliente, documentoNormalizado);
	}

	private void executarCadastro(String sql, ClienteResponse cliente, String documentoNormalizado) {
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
		} catch (DuplicateKeyException exception) {
			throw new DefaultErrorException("CPF ou CNPJ já cadastrado.", HttpStatus.CONFLICT);
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao salvar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	public void atualizar(ClienteResponse cliente, String documentoNormalizado) {
		String sql = """
				UPDATE clientes
				SET nome = :nome, documento = :documento, documento_normalizado = :documentoNormalizado,
				    cep = :cep, endereco = :endereco, numero = :numero, complemento = :complemento,
				    bairro = :bairro, cidade = :cidade, uf = :uf, telefone = :telefone,
				    celular = :celular, email = :email, contato = :contato
				WHERE id = :id
				""";
		try {
			namedParameterJdbcTemplate.update(sql, parametrosCliente(cliente, documentoNormalizado)
					.addValue("id", cliente.getId()));
		} catch (DataAccessException exception) {
			throw new DefaultErrorException("Erro ao atualizar o cliente.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private MapSqlParameterSource parametrosCliente(ClienteResponse cliente, String documentoNormalizado) {
		return new MapSqlParameterSource()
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
				.addValue("contato", cliente.getContato());
	}
}
