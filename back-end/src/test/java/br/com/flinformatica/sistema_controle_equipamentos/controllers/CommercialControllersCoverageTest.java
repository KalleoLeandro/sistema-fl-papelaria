package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.bson.types.Binary;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import br.com.flinformatica.sistema_controle_equipamentos.models.mongo.ImagemDocumento;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarItensOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AprovarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoPdvRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.ReabrirOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaFechamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoDiaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ImagemResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.NotificacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ServicoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.AgendamentoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ImagemService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ProdutoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ServicoService;

class CommercialControllersCoverageTest {

	@Test
	void deveCobrirProdutoServicoClienteENotificacaoControllers() {
		ProdutoService produtoService = mock(ProdutoService.class);
		ProdutoController produtoController = new ProdutoController(produtoService);
		ProdutoResponse produto = new ProdutoResponse();
		CadastrarProdutoRequest cadastrarProduto = new CadastrarProdutoRequest();
		AtualizarProdutoRequest atualizarProduto = new AtualizarProdutoRequest();
		when(produtoService.cadastrar(cadastrarProduto)).thenReturn(12);
		when(produtoService.listarPorPagina(10, 1, "teste")).thenReturn(Map.of("total", 1));
		when(produtoService.listarAtivos()).thenReturn(List.of(produto));
		when(produtoService.listarEmFalta()).thenReturn(List.of(produto));
		when(produtoService.buscarPorId(12)).thenReturn(produto);

		assertEquals(12, produtoController.cadastrar(cadastrarProduto).getBody());
		assertEquals(HttpStatus.OK, produtoController.listar(10, 1, "teste").getStatusCode());
		assertEquals(List.of(produto), produtoController.listarAtivos().getBody());
		assertEquals(List.of(produto), produtoController.listarEmFalta().getBody());
		assertEquals(produto, produtoController.buscarPorId(12).getBody());
		assertEquals(HttpStatus.NO_CONTENT, produtoController.atualizar(atualizarProduto).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, produtoController.excluir(12).getStatusCode());

		ServicoService servicoService = mock(ServicoService.class);
		ServicoController servicoController = new ServicoController(servicoService);
		ServicoResponse servico = new ServicoResponse();
		CadastrarServicoRequest cadastrarServico = new CadastrarServicoRequest();
		AtualizarServicoRequest atualizarServico = new AtualizarServicoRequest();
		when(servicoService.listarPorPagina(10, 1, "teste")).thenReturn(Map.of("total", 1));
		when(servicoService.listarAtivos()).thenReturn(List.of(servico));
		when(servicoService.buscarPorCodigo(7)).thenReturn(servico);

		when(servicoService.cadastrar(cadastrarServico)).thenReturn(42);
		var criado = servicoController.cadastrar(cadastrarServico);
		assertEquals(HttpStatus.CREATED, criado.getStatusCode());
		assertEquals(42, criado.getBody());
		assertEquals(HttpStatus.OK, servicoController.listar(10, 1, "teste").getStatusCode());
		assertEquals(List.of(servico), servicoController.listarAtivos().getBody());
		assertEquals(servico, servicoController.buscarPorCodigo(7).getBody());
		assertEquals(HttpStatus.NO_CONTENT, servicoController.atualizar(atualizarServico).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, servicoController.excluir(7).getStatusCode());

		ClienteService clienteService = mock(ClienteService.class);
		ClienteController clienteController = new ClienteController(clienteService);
		ClienteResponse cliente = ClienteResponse.builder().nome("Ana").build();
		when(clienteService.buscarPorDocumento("123", "f")).thenReturn(cliente);
		when(clienteService.buscarPorNomeOuDocumento("Ana", "f")).thenReturn(List.of(cliente));
		when(clienteService.buscarPorNomeOuDocumento("vazio", "f")).thenReturn(List.of());
		assertEquals(cliente, clienteController.buscarPorDocumento("123", "f").getBody());
		assertEquals(HttpStatus.NO_CONTENT, clienteController.buscarPorDocumento("999", "f").getStatusCode());
		assertEquals(List.of(cliente), clienteController.buscarPorNomeOuDocumento("Ana", "f").getBody());
		assertEquals(List.of(), clienteController.buscarPorNomeOuDocumento("vazio", "f").getBody());

		NotificacaoService notificacaoService = mock(NotificacaoService.class);
		NotificacaoController notificacaoController = new NotificacaoController(notificacaoService);
		NotificacaoResponse notificacao = NotificacaoResponse.builder().id("n1").build();
		when(notificacaoService.listarMinhas(5)).thenReturn(List.of(notificacao));
		when(notificacaoService.contarNaoLidas()).thenReturn(3L);
		assertEquals(List.of(notificacao), notificacaoController.listar(5).getBody());
		assertEquals(3L, notificacaoController.contarNaoLidas().getBody().get("quantidade"));
		assertEquals(HttpStatus.NO_CONTENT, notificacaoController.marcarComoLida("n1").getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, notificacaoController.marcarTodasComoLidas().getStatusCode());
		verify(notificacaoService).marcarComoLida("n1");
		verify(notificacaoService).marcarTodasComoLidas();
	}

	@Test
	void deveCobrirAgendamentoOrcamentoVendaCaixaEImagemControllers() {
		AgendamentoService agendamentoService = mock(AgendamentoService.class);
		AgendamentoController agendamentoController = new AgendamentoController(agendamentoService);
		AgendamentoResponse agendamento = new AgendamentoResponse();
		CadastrarAgendamentoRequest cadastrarAgendamento = new CadastrarAgendamentoRequest();
		AtualizarAgendamentoRequest atualizarAgendamento = new AtualizarAgendamentoRequest();
		when(agendamentoService.listarPorPagina(10, 1)).thenReturn(Map.of("total", 1));
		when(agendamentoService.buscarPorId(6)).thenReturn(agendamento);
		assertEquals(HttpStatus.CREATED, agendamentoController.cadastrar(cadastrarAgendamento).getStatusCode());
		assertEquals(HttpStatus.OK, agendamentoController.listarPorPagina(10, 1).getStatusCode());
		assertEquals(agendamento, agendamentoController.buscarPorId(6).getBody());
		assertEquals(HttpStatus.NO_CONTENT, agendamentoController.atualizar(atualizarAgendamento).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, agendamentoController.excluirPorId(6).getStatusCode());

		FluxoComercialService fluxoService = mock(FluxoComercialService.class);
		OrcamentoController orcamentoController = new OrcamentoController(fluxoService);
		var operacoes = mock(br.com.flinformatica.sistema_controle_equipamentos.services.VendaOperacaoService.class);
        when(operacoes.executar(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenAnswer(chamada -> chamada.<java.util.function.Supplier<VendaResponse>>getArgument(3).get());
        VendaController vendaController = new VendaController(fluxoService, operacoes);
        String chave = "d1be7994-125f-4b0a-b874-fa308d6db546";
		CaixaController caixaController = new CaixaController(fluxoService);
		OrcamentoResponse orcamento = OrcamentoResponse.builder().id(1).build();
		VendaResponse venda = VendaResponse.builder().id(2).build();
		CaixaResumoDiaResponse resumo = CaixaResumoDiaResponse.builder().build();
		CaixaFechamentoResponse fechamento = CaixaFechamentoResponse.builder().id(3).build();
		CriarOrcamentoRequest criarOrcamento = new CriarOrcamentoRequest();
		CriarOrcamentoPdvRequest criarPdv = new CriarOrcamentoPdvRequest();
		AtualizarItensOrcamentoRequest atualizarItens = new AtualizarItensOrcamentoRequest();
		RejeitarOrcamentoRequest rejeitar = new RejeitarOrcamentoRequest();
		ReabrirOrcamentoRequest reabrir = new ReabrirOrcamentoRequest();
		AprovarOrcamentoRequest aprovar = new AprovarOrcamentoRequest();
		CriarVendaRequest criarVenda = new CriarVendaRequest();
		AtualizarVendaRequest atualizarVenda = new AtualizarVendaRequest();
		FecharCaixaRequest fecharCaixa = new FecharCaixaRequest();
		when(fluxoService.buscarOrcamentoPorId(1)).thenReturn(orcamento);
		when(fluxoService.buscarOrcamentoPorOrigem("PDV", 1)).thenReturn(orcamento);
		when(fluxoService.listarOrcamentosPorPagina(10, 1, "Ana", "PDV", new br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem(null, null))).thenReturn(Map.of("total", 1));
		when(fluxoService.criarOrcamento(criarOrcamento)).thenReturn(orcamento);
		when(fluxoService.criarOrcamentoPdv(criarPdv)).thenReturn(orcamento);
		when(fluxoService.atualizarItens(atualizarItens)).thenReturn(orcamento);
		when(fluxoService.rejeitarOrcamento(rejeitar)).thenReturn(orcamento);
		when(fluxoService.reabrirOrcamento(reabrir)).thenReturn(orcamento);
		when(fluxoService.aprovarOrcamento(aprovar)).thenReturn(venda);
		when(fluxoService.criarVenda(criarVenda)).thenReturn(venda);
		when(fluxoService.buscarVendaPorId(2)).thenReturn(venda);
		when(fluxoService.atualizarVenda(atualizarVenda)).thenReturn(venda);
		when(fluxoService.listarVendasPorPagina(10, 1, "Ana", new br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem(null, null))).thenReturn(Map.of("total", 1));
		when(fluxoService.buscarResumoCaixaDia()).thenReturn(resumo);
		when(fluxoService.fecharCaixa(fecharCaixa)).thenReturn(fechamento);
		assertEquals(orcamento, orcamentoController.buscarPorId(1).getBody());
		assertEquals(orcamento, orcamentoController.buscarPorOrigem("PDV", 1).getBody());
		assertEquals(HttpStatus.OK, orcamentoController.listar(10, 1, "Ana", "PDV", null, null).getStatusCode());
		assertEquals(HttpStatus.CREATED, orcamentoController.criar(criarOrcamento).getStatusCode());
		assertEquals(HttpStatus.CREATED, orcamentoController.criarPdv(criarPdv).getStatusCode());
		assertEquals(orcamento, orcamentoController.atualizarItens(atualizarItens).getBody());
		assertEquals(orcamento, orcamentoController.rejeitar(rejeitar).getBody());
		assertEquals(orcamento, orcamentoController.reabrir(reabrir).getBody());
		assertEquals(venda, vendaController.aprovarOrcamento(chave, aprovar).getBody());
		assertEquals(venda, vendaController.criar(chave, criarVenda).getBody());
		assertEquals(venda, vendaController.buscarPorId(2).getBody());
		assertEquals(venda, vendaController.atualizar(chave, atualizarVenda).getBody());
		assertEquals(HttpStatus.OK, vendaController.listar(10, 1, "Ana", null, null).getStatusCode());
		assertEquals(resumo, caixaController.resumoDia().getBody());
		assertEquals(fechamento, caixaController.fechar(fecharCaixa).getBody());

		ImagemService imagemService = mock(ImagemService.class);
		ImagemController imagemController = new ImagemController(imagemService);
		MockMultipartFile arquivo = new MockMultipartFile("arquivo", "foto.png", "image/png", new byte[] { 1, 2 });
		ImagemResponse imagem = ImagemResponse.builder().id("img").build();
		ImagemDocumento documento = ImagemDocumento.builder()
				.id("img")
				.nomeArquivo("foto.png")
				.contentType("image/png")
				.conteudo(new Binary(new byte[] { 1, 2 }))
				.build();
		when(imagemService.salvar("PRODUTO", 1, "CAT", true, arquivo)).thenReturn(imagem);
		when(imagemService.listar("PRODUTO", 1, null)).thenReturn(List.of(imagem));
		when(imagemService.buscarConteudo("img")).thenReturn(documento);
		assertEquals(HttpStatus.CREATED, imagemController.upload("PRODUTO", 1, "CAT", true, arquivo).getStatusCode());
		assertEquals(List.of(imagem), imagemController.listar("PRODUTO", 1, null).getBody());
		assertArrayEquals(new byte[] { 1, 2 }, imagemController.conteudo("img").getBody());
		assertEquals(HttpStatus.NO_CONTENT, imagemController.excluir("img").getStatusCode());
		verify(imagemService).excluir("img");
	}
}
