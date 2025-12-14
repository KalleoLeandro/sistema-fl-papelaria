package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;

public interface AvulsoService {
	
	public void cadastrar(CadastrarAvulsoRequest request, String token);
	
	public Map<String, Object> listarPorPagina(int limit, int page);
	public Map<String, Object> listarPorAtributoEPagina(int limit, int page, String pesquisa);
	
	public AvulsoResponse buscarPorId(int id);
	
	public void atualizar(AtualizarAvulsoRequest request, String token);
	
	public void alterarStatus(int id, int status, String motivo_cancelamento, String token);
	
	public void excluir(int id, String token);

}
