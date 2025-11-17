package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoManutencao;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoManutencao;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoManutencaoResponse;

public interface HistoricoManutencaoService {
	
	public void cadastrar(CadastrarHistoricoManutencao request);
	
	public Map<String, Object> listarPorPagina(int limit, int page, int id);
	
	public HistoricoManutencaoResponse buscarPorId(int id);
	
	public void atualizar(AtualizarHistoricoManutencao request);
	
	public void excluir(int id);
}
