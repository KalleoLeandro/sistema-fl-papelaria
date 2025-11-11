package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoAtendimentoResponse;

public interface HistoricoAtendimentoService {

	public void cadastrar(CadastrarHistoricoAtendimento request);

	public Map<String, Object> listarPorPagina(int limit, int page, int id);

	public HistoricoAtendimentoResponse buscarPorId(int id);
	
	public void atualizar(AtualizarHistoricoAtendimento request);
	
	public void excluir(int id);
}
