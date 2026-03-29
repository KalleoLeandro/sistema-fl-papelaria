package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;
import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;

public interface ProdutoService {

	void cadastrar(CadastrarProdutoRequest request);

	Map<String, Object> listarPorPagina(int limit, int page);

	List<ProdutoResponse> listarAtivos();

	List<ProdutoResponse> listarEmFalta();

	ProdutoResponse buscarPorId(int id);

	void atualizar(AtualizarProdutoRequest request);

	void excluir(int id);
}

