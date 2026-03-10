package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;

public interface ManutencaoService {
	
	public void cadastrar(CadastrarManutencaoRequest request);
	
	public Map<String, Object> listarPorPagina(int limit, int page, int id);
	
	public ManutencaoResponse buscarPorId(int id);
	
	public void atualizar(AtualizarManutencaoRequest request);
	
	public void alterarStatus(int id, int status, String motivo_cancelamento);

	
	public void excluir(int id);
}
