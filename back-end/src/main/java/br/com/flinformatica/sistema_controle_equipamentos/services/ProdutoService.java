package br.com.flinformatica.sistema_controle_equipamentos.services;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OpcaoProduto;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FichaProdutoRequest;

import java.util.List;
import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;

public interface ProdutoService {

	int cadastrar(CadastrarProdutoRequest request);

	Map<String, Object> listarPorPagina(int limit, int page, String pesquisa);

	List<ProdutoResponse> listarAtivos();

	List<ProdutoResponse> listarEmFalta();

	ProdutoResponse buscarPorId(int id);

	void atualizar(AtualizarProdutoRequest request);

	void excluir(int id);

    List<String> listarOpcoes(OpcaoProduto tipo);

    List<String> listarFornecedores();

    String criarOpcao(OpcaoProduto tipo, String nome);

    void salvarFicha(int id, FichaProdutoRequest ficha);

    void salvarCodigos(int id, List<String> codigos, String ncm);
}
