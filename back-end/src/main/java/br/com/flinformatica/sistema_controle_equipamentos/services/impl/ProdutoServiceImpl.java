package br.com.flinformatica.sistema_controle_equipamentos.services.impl;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OpcaoProduto;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FichaProdutoRequest;

import java.util.List;
import java.util.Map;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.OrdenacaoPagina;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ProdutoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ImagemService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ProdutoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProdutoServiceImpl implements ProdutoService {

	private final ProdutoRepository repository;
	private final ImagemService imagemService;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;

	@Override
	@Transactional
	public int cadastrar(CadastrarProdutoRequest request) {
		return repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual());
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> listarPorPagina(int limit, int page, String pesquisa) {
		Map<String, Object> resultado = OrdenacaoPagina.PRODUTOS.porImagem()
                ? repository.listarPorPagina(limit, page, pesquisa, imagemService.produtosComImagemExibicao())
                : repository.listarPorPagina(limit, page, pesquisa);
		@SuppressWarnings("unchecked")
		List<ProdutoResponse> produtos = (List<ProdutoResponse>) resultado.get("lista");
		enriquecerImagemExibicao(produtos);
		return resultado;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProdutoResponse> listarAtivos() {
		List<ProdutoResponse> produtos = repository.listarAtivos();
		enriquecerImagemExibicao(produtos);
		return produtos;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ProdutoResponse> listarEmFalta() {
		List<ProdutoResponse> produtos = repository.listarEmFalta();
		enriquecerImagemExibicao(produtos);
		return produtos;
	}

	@Override
	@Transactional(readOnly = true)
	public ProdutoResponse buscarPorId(int id) {
		ProdutoResponse produto = repository.buscarPorId(id);
		enriquecerImagemExibicao(List.of(produto));
		return produto;
	}

	@Override
	@Transactional
	public void atualizar(AtualizarProdutoRequest request) {
		repository.buscarPorId(request.getId());
		repository.atualizar(request);
		notificacaoService.notificarAlteracao("PRODUTO", request.getId(), "atualizou");
	}

	@Override
	@Transactional
	public void excluir(int id) {
		repository.buscarPorId(id);
		repository.excluir(id);
	}

	private void enriquecerImagemExibicao(List<ProdutoResponse> produtos) {
		Map<Integer, String> imagens = imagemService.buscarIdsImagemExibicaoProduto(
				produtos.stream().map(ProdutoResponse::getId).toList());
		produtos.forEach(produto -> produto.setImagem_exibicao_id(imagens.get(produto.getId())));
	}

    @Override
    @Transactional(readOnly = true)
    public List<String> listarOpcoes(OpcaoProduto tipo) {
        return repository.listarOpcoes(tipo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> listarFornecedores() {
        return repository.listarFornecedores();
    }

    @Override
    @Transactional
    public String criarOpcao(OpcaoProduto tipo, String nome) {
        String texto = nome == null ? "" : nome.strip().replaceAll("\\s+", " ");
        if (texto.isEmpty() || texto.length() > 100) {
            throw new DefaultErrorException("Informe um nome de até 100 caracteres.", HttpStatus.BAD_REQUEST);
        }
        return repository.criarOpcao(tipo, texto);
    }

    @Override
    @Transactional
    public void salvarFicha(int id, FichaProdutoRequest ficha) {
        repository.salvarFicha(id, ficha);
        notificacaoService.notificarAlteracao("PRODUTO", id, "atualizou");
    }

    @Override
    @Transactional
    public void salvarCodigos(int id, List<String> codigos, String ncm) {
        repository.salvarCodigos(id, codigos, ncm);
        notificacaoService.notificarAlteracao("PRODUTO", id, "atualizou");
    }
}
