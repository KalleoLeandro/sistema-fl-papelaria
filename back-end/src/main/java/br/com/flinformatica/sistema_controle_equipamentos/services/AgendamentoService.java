package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;

public interface AgendamentoService {

	public void cadastrar(CadastrarAgendamentoRequest request);

	public Map<String, Object> listarPorPagina(int limit, int page);

	public AgendamentoResponse buscarPorId(int id);

	public void atualizar(AtualizarAgendamentoRequest request);

	public void excluir(int id);
}

