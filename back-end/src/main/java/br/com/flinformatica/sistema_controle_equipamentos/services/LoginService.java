package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;
import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.LoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginResponse;

public interface LoginService {
	
	public LoginResponse validarLogin(LoginRequest request);
	
	public boolean validarToken(String token);
	
	public void cadastrar(CadastroLoginRequest request, String token);
	
	public Map<String, Object> listarPorPagina(int limit, int page);
	
	public List<ExecutorResponse> listarTodos();
	
	public LoginAtualizacaoResponse buscarPorId(int id);
	
	public List<ExecutorResponse> buscarPorNome(String nome);
	
	public ExecutorResponse buscarPorToken(String token);
	
	public void atualizar(AtualizarLoginRequest request, String token);
	
	public void excluir(int id, String token);
	
	public Map<String, String> retornarPerfil(String token);
	
	

}
