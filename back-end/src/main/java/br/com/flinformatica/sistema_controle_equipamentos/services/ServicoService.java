package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;
import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ServicoResponse;

public interface ServicoService {

	int cadastrar(CadastrarServicoRequest request);

	Map<String, Object> listarPorPagina(int limit, int page, String pesquisa);

	List<ServicoResponse> listarAtivos();

	ServicoResponse buscarPorCodigo(int codigo);

	void atualizar(AtualizarServicoRequest request);

	void excluir(int codigo);
}

