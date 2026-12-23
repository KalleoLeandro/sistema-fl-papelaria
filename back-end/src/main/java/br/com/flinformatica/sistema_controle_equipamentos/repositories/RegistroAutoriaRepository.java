package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;

@Repository
@RequiredArgsConstructor
public class RegistroAutoriaRepository {

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	public Integer buscarIdUsuarioCriacao(String tipoRegistro, long registroId) {
		String tabela = resolverTabela(tipoRegistro);
		String sql = "SELECT id_usuario_criacao FROM " + tabela + " WHERE " + (("produtos".equals(tabela) || "servicos".equals(tabela)) ? "codigo" : "id") + " = :id";
		try {
			return namedParameterJdbcTemplate.queryForObject(sql,
					new MapSqlParameterSource("id", registroId), Integer.class);
		} catch (EmptyResultDataAccessException exception) {
			return null;
		} catch (Exception exception) {
			throw new DefaultErrorException("Erro ao consultar a autoria do registro.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private String resolverTabela(String tipoRegistro) {
		String tipoNormalizado = tipoRegistro == null ? "" : tipoRegistro.trim().toUpperCase();
		return switch (tipoNormalizado) {
		case "EMPRESA" -> "empresas";
		case "EQUIPAMENTO" -> "equipamentos";
		case "MANUTENCAO" -> "manutencao";
		case "ATENDIMENTO" -> "chamados";
		case "AVULSO" -> "ordens_servico";
		case "AGENDAMENTO" -> "agendamentos";
		case "PRODUTO" -> "produtos";
		case "SERVICO" -> "servicos";
		case "ORCAMENTO" -> "orcamentos";
		case "VENDA" -> "vendas";
		default -> throw new DefaultErrorException("Tipo de registro invalido para notificacao.", HttpStatus.BAD_REQUEST);
		};
	}
}
