package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;

public interface AtendimentoService {

	public void cadastrar(CadastrarAtendimentoRequest request);

	public Map<String, Object> listarPorPagina(int limit, int page, int id);

	public AtendimentoResponse buscarPorId(int id);
	
	public void atualizar(AtualizarAtendimentoRequest request);
	
	public void alterarStatus(int id, int status, String motivo_cancelamento);
	
	public void excluir(int id);
}
