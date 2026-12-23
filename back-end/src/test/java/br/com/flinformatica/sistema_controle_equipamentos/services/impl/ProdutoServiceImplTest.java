package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ProdutoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ImagemService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceImplTest {

	@Mock
	private ProdutoRepository repository;
	@Mock
	private ImagemService imagemService;
	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private NotificacaoService notificacaoService;

	private ProdutoServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new ProdutoServiceImpl(repository, imagemService, currentUserService, notificacaoService);
	}

	@Test
	void deveCadastrarComUsuarioAtual() {
		CadastrarProdutoRequest request = new CadastrarProdutoRequest();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(7);
		when(repository.cadastrar(request, 7)).thenReturn(33);

		assertEquals(33, service.cadastrar(request));
		verify(repository).cadastrar(request, 7);
	}

	@Test
	void deveEnriquecerImagemNaListagemPaginada() {
		ProdutoResponse produto = ProdutoResponse.builder().id(10).build();
		Map<String, Object> resultado = new HashMap<>();
		resultado.put("lista", List.of(produto));
		when(repository.listarPorPagina(20, 1, "")).thenReturn(resultado);
		when(imagemService.buscarIdsImagemExibicaoProduto(List.of(10))).thenReturn(Map.of(10, "img-10"));

		assertEquals(resultado, service.listarPorPagina(20, 1, ""));

		assertEquals("img-10", produto.getImagem_exibicao_id());
	}

	@Test
	void deveEnriquecerImagemEmListasEBuscaPorId() {
		ProdutoResponse ativo = ProdutoResponse.builder().id(1).build();
		ProdutoResponse emFalta = ProdutoResponse.builder().id(2).build();
		ProdutoResponse porId = ProdutoResponse.builder().id(3).build();
		when(repository.listarAtivos()).thenReturn(List.of(ativo));
		when(repository.listarEmFalta()).thenReturn(List.of(emFalta));
		when(repository.buscarPorId(3)).thenReturn(porId);
		when(imagemService.buscarIdsImagemExibicaoProduto(anyList()))
				.thenReturn(Map.of(1, "img-1"))
				.thenReturn(Map.of(2, "img-2"))
				.thenReturn(Map.of(3, "img-3"));

		assertEquals("img-1", service.listarAtivos().get(0).getImagem_exibicao_id());
		assertEquals("img-2", service.listarEmFalta().get(0).getImagem_exibicao_id());
		assertEquals("img-3", service.buscarPorId(3).getImagem_exibicao_id());
	}

	@Test
	void deveAtualizarEExcluirComNotificacao() {
		AtualizarProdutoRequest request = new AtualizarProdutoRequest();
		request.setId(8);

		service.atualizar(request);
		service.excluir(8);

		verify(repository, times(2)).buscarPorId(8);
		verify(repository).atualizar(request);
		verify(repository).excluir(8);
		verify(notificacaoService).notificarAlteracao("PRODUTO", 8, "atualizou");
	}
}
