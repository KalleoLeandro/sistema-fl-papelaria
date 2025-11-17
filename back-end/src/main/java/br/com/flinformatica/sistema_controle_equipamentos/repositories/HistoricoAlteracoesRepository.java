package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class HistoricoAlteracoesRepository {
	
	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	
	
	public void cadastrar(CadastroHistoricoAlteracaoDTO request) {
		String sql = "INSERT INTO historico_alteracoes(tabela, nome_usuario, tipo_alteracao, data_alteracao, id_tabela) values (:tabela, :nome_usuario, :tipo_alteracao, :data_alteracao, :id_tabela)";		
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("tabela", request.getTabela())
				.addValue("nome_usuario", request.getNome_usuario())
				.addValue("tipo_alteracao", request.getTipo_alteracao())
				.addValue("data_alteracao", request.getData_alteracao())
				.addValue("id_tabela", request.getId_tabela());				
		try {
			namedParameterJdbcTemplate.update(sql, params);
		} catch (DataAccessException e) {
			e.printStackTrace();
			throw new DefaultErrorException("Erro ao gravar os dados na base", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

}
