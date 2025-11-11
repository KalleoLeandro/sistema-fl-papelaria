package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;

public interface EmpresaService {
	
	public void cadastrar(CadastrarEmpresaRequest request);
	
	public Map<String, Object> listarPorPagina(int limit, int page);
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome);
	
	public void atualizar(AtualizarEmpresaRequest request);
	
	public void excluir(int id);
	
	public EmpresaResponse buscarPorId(int id);
	
	public void salvarInfraestrutura(String texto, int id);

}
