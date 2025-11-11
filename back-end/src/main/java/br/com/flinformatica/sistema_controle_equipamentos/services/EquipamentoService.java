package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;

public interface EquipamentoService {
	
	public void cadastrar(CadastrarEquipamentoRequest request);

	public Map<String, Object> listarPorPagina(int limit, int page, int id_empresa);
	
	public EquipamentoResponse buscarPorId(int id);
	
	public void atualizar(AtualizarEquipamentoRequest request);
	
	public void excluir(int id);


}
