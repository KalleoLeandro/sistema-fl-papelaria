package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OrigemComercialDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarItensOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AprovarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.OrcamentoItemRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.ReabrirOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaFechamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoPagamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoItemResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FluxoComercialRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;

@ExtendWith(MockitoExtension.class)
class FluxoComercialServiceImplTest {
    @Test
    void rejeicaoDeOsExigeJustificativa() {
        var pedido = new RejeitarOrcamentoRequest();
        pedido.setId_orcamento(30);
        pedido.setMotivo("   ");
        when(repository.buscarOrcamentoPorId(30)).thenReturn(OrcamentoResponse.builder()
                .id(30).status("ABERTO").id_ordem_servico(7).build());
        assertThrows(DefaultErrorException.class, () -> service.rejeitarOrcamento(pedido));
        verify(repository, org.mockito.Mockito.never()).finalizarOsPorRejeicao(eq(7), eq(30), org.mockito.ArgumentMatchers.anyString());
    }

	@Mock
	private FluxoComercialRepository repository;
	@Mock
	private ClienteService clienteService;
	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private NotificacaoService notificacaoService;

	private FluxoComercialServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new FluxoComercialServiceImpl(repository, clienteService, currentUserService, notificacaoService, org.mockito.Mockito.mock(br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService.class));
	}

	@Test
	void deveBloquearCriacaoDeOrcamentoNoPdv() {
		assertThrows(DefaultErrorException.class, () -> service.criarOrcamentoPdv(null));
		verifyNoInteractions(repository);
	}

	@Test
	void deveDelegarBuscasEListagensComPaginacaoNormalizada() {
		OrcamentoResponse orcamento = OrcamentoResponse.builder().id(1).build();
		VendaResponse venda = VendaResponse.builder().id(2).build();
		Map<String, Object> resultado = Map.of("total", 0);
		when(repository.buscarOrcamentoPorId(1)).thenReturn(orcamento);
		when(repository.buscarOrcamentoPorOrigem("AVULSO", 3)).thenReturn(orcamento);
		when(repository.listarOrcamentosPorPagina(10, 1, "Ana", "PDV", null)).thenReturn(resultado);
		when(repository.buscarVendaPorId(2)).thenReturn(venda);
		when(repository.listarVendasPorPagina(100, 1, "Ana", null)).thenReturn(resultado);

		assertEquals(orcamento, service.buscarOrcamentoPorId(1));
		assertEquals(orcamento, service.buscarOrcamentoPorOrigem("AVULSO", 3));
		assertEquals(resultado, service.listarOrcamentosPorPagina(0, 0, "Ana", "PDV", null));
		assertEquals(venda, service.buscarVendaPorId(2));
		assertEquals(resultado, service.listarVendasPorPagina(200, -5, "Ana", null));
	}

	@Test
	void deveBloquearOrigemDeAtendimentoEReaproveitarOrcamentoVinculadoAOs() {
		assertThrows(DefaultErrorException.class, () -> service.criarOrcamento(null));
		var request = new CriarOrcamentoRequest();
		request.setOrigem_tipo("ATENDIMENTO");
		request.setOrigem_id(10);
		assertThrows(DefaultErrorException.class, () -> service.criarOrcamento(request));

		request.setOrigem_tipo("AVULSO");
		when(repository.buscarUltimoIdOrcamentoPorOrigemQualquerStatus("AVULSO", 10)).thenReturn(40);
		when(repository.buscarOrcamentoPorId(40)).thenReturn(OrcamentoResponse.builder().id(40).status("REJEITADO").build());
		assertEquals(40, service.criarOrcamento(request).getId());
	}

	@Test
	void deveCriarOrcamentoSemOsComConsumidorFinalPorPadrao() {
		var request = new CriarOrcamentoRequest();
		request.setOrigem_tipo("LIVRE");
		var origem = OrigemComercialDTO.builder().origemTipo("LIVRE").clienteNome("Consumidor final").build();
		var orcamento = OrcamentoResponse.builder().id(51).origem_tipo("LIVRE").cliente_nome("Consumidor final").build();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(3);
		when(repository.inserirOrcamento(eq(null), eq(origem), contains("manualmente"), eq(3))).thenReturn(51);
		when(repository.buscarOrcamentoPorId(51)).thenReturn(orcamento);

		assertEquals(orcamento, service.criarOrcamento(request));
		verify(repository, never()).bloquearOs(anyInt());
	}

	@Test
	void deveCriarOrcamentoPorOrigemQuandoNaoExisteAtivo() {
		CriarOrcamentoRequest request = new CriarOrcamentoRequest();
		request.setOrigem_tipo("AVULSO");
		request.setOrigem_id(5);
		OrigemComercialDTO origem = OrigemComercialDTO.builder()
				.origemId(5)
				.origemTipo("AVULSO")
				.clienteNome("Cliente origem")
				.clienteDocumento("999")
				.build();
		when(repository.buscarUltimoIdOrcamentoPorOrigemQualquerStatus("AVULSO", 5)).thenReturn(null);
		when(repository.buscarOrigem("AVULSO", 5)).thenReturn(origem);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(3);
		when(repository.inserirOrcamento(eq(null), eq(origem), contains("OS"), eq(3))).thenReturn(50);
		when(repository.buscarOrcamentoPorId(50)).thenReturn(OrcamentoResponse.builder().id(50).build());

		assertEquals(50, service.criarOrcamento(request).getId());
	}

	@Test
	void deveValidarOrigemObrigatoriaNoOrcamento() {
		CriarOrcamentoRequest request = new CriarOrcamentoRequest();
		request.setOrigem_tipo("AVULSO");
		request.setOrigem_id(0);

		assertThrows(DefaultErrorException.class, () -> service.criarOrcamento(request));
	}

	@Test
	void deveCriarOrcamentoLivreComItensSemAtualizarOriginal() {
        var request = requestItens();
        request.setId_orcamento(70);
        request.setCliente_nome("Ana");
        var origem = OrigemComercialDTO.builder().origemTipo("LIVRE").clienteNome("Ana").build();
        var novo = OrcamentoResponse.builder().id(71).origem_tipo("LIVRE").status("ABERTO").build();
        when(currentUserService.buscarIdUsuarioAtual()).thenReturn(3);
        when(repository.inserirOrcamento(eq(null), eq(origem), contains("Nova observacao"), eq(3))).thenReturn(71);
        when(repository.buscarOrcamentoPorId(71)).thenReturn(novo);

        assertEquals(71, service.criarOrcamentoComItens(request).getId());
        verify(repository).inserirItemOrcamento(eq(71), org.mockito.ArgumentMatchers.any());
        verify(repository, never()).removerItensOrcamento(70);
        verify(repository, never()).bloquearOs(anyInt());
    }

    @Test
    void deveAtualizarItensCalculandoTotaisECodigo() {
		AtualizarItensOrcamentoRequest request = requestItens();
		request.setId_orcamento(70);
		request.setDesconto_financeiro(new BigDecimal("5.00"));
		request.setAcrescimo_financeiro(new BigDecimal("2.00"));
		request.setCliente_nome("Cliente novo");
		request.setCliente_documento("444");
		OrcamentoResponse orcamento = OrcamentoResponse.builder()
				.id(70)
				.origem_tipo("PDV")
				.status("ABERTO")
				.build();
		when(repository.buscarOrcamentoPorId(70)).thenReturn(orcamento, orcamento, OrcamentoResponse.builder().id(70).total_geral(new BigDecimal("92.00")).build());

		assertEquals(new BigDecimal("92.00"), service.atualizarItens(request).getTotal_geral());

		verify(repository).removerItensOrcamento(70);
		verify(repository).inserirItemOrcamento(eq(70), org.mockito.ArgumentMatchers.argThat(item ->
				"PRODUTO".equals(item.getTipo_item())
						&& new BigDecimal("95.00").equals(item.getValor_total())
						&& item.getOrdem() == 1));
		verify(repository).atualizarCodigoOrcamento(70, "PDV-000070");
		verify(repository).atualizarResumoOrcamento(eq(70), eq("Cliente novo"), eq("444"), eq(request.getValidade_em()),
				eq(new BigDecimal("5.00")), eq(new BigDecimal("2.00")), eq(new BigDecimal("95.00")),
				eq(new BigDecimal("10.00")), eq(new BigDecimal("2.00")), eq(new BigDecimal("92.00")),
				eq("ABERTO"), eq("Nova observacao"));
		verify(notificacaoService).notificarAlteracao("ORCAMENTO", 70, "atualizou");
	}

	@Test
	void deveValidarItensEStatusAoAtualizarOrcamento() {
		when(repository.buscarOrcamentoPorId(80)).thenReturn(OrcamentoResponse.builder().status("APROVADO").build());
		AtualizarItensOrcamentoRequest request = requestItens();
		request.setId_orcamento(80);
		assertThrows(DefaultErrorException.class, () -> service.atualizarItens(request));

		when(repository.buscarOrcamentoPorId(81)).thenReturn(OrcamentoResponse.builder().status("ABERTO").build());
		request.setId_orcamento(81);
		request.setItens(List.of(new OrcamentoItemRequest(null, null, null, "Desc", BigDecimal.ONE, BigDecimal.ONE, null, null, null)));
		assertThrows(DefaultErrorException.class, () -> service.atualizarItens(request));

		request.setItens(List.of(new OrcamentoItemRequest("SERVICO", null, 1, "Desc", BigDecimal.ZERO, BigDecimal.ONE, null, null, null)));
		assertThrows(DefaultErrorException.class, () -> service.atualizarItens(request));

		request.setItens(List.of(new OrcamentoItemRequest("SERVICO", null, 1, "Desc", BigDecimal.ONE, new BigDecimal("-1"), null, null, null)));
		assertThrows(DefaultErrorException.class, () -> service.atualizarItens(request));

		request.setItens(List.of(new OrcamentoItemRequest("SERVICO", null, 1, "Desc", BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("101"), null, null)));
		assertThrows(DefaultErrorException.class, () -> service.atualizarItens(request));
	}

	@Test
	void deveAprovarOrcamentoERegistrarPagamentos() {
		AprovarOrcamentoRequest request = new AprovarOrcamentoRequest();
		request.setId_orcamento(90);
		request.setForma_pagamento("CARTAO");
		request.setObservacoes("finalizar");
		request.setPagamentos(List.of(new PagamentoVendaRequest(LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).atTime(12, 0), "PIX",
				new BigDecimal("95.00"), "ok")));
		OrcamentoResponse orcamento = orcamentoComItem(90, "ABERTO");
		VendaResponse venda = VendaResponse.builder().id(190).build();
		when(repository.buscarOrcamentoPorId(90)).thenReturn(orcamento);
		when(repository.buscarVendaPorOrcamento(90)).thenReturn(null);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(10);
		when(repository.inserirVenda("VEN-90", orcamento, "CARTAO_CREDITO", "finalizar", 10)).thenReturn(190);
		when(repository.inserirPagamento(eq(190), eq("PAG-190"), eq(LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).atTime(12, 0)),
				eq("PIX"), eq(new BigDecimal("95.00")), eq("ok"))).thenReturn(300);
		when(repository.buscarVendaPorId(190)).thenReturn(venda);

		assertEquals(venda, service.aprovarOrcamento(request));

		verify(repository).inserirItemVenda(eq(190), org.mockito.ArgumentMatchers.any(OrcamentoItemResponse.class));
		verify(repository).aprovarOrcamento(eq(90), org.mockito.ArgumentMatchers.any(LocalDateTime.class));
		verify(repository).registrarEventoOutbox(eq("PAGAMENTO"), eq(300L), eq("PAGAMENTO_REGISTRADO"),
				org.mockito.ArgumentMatchers.anyMap());
		verify(notificacaoService).notificarAlteracao("ORCAMENTO", 90, "aprovou");
	}

	@Test
	void deveValidarAprovacaoDeOrcamento() {
		AprovarOrcamentoRequest request = new AprovarOrcamentoRequest();
		request.setId_orcamento(91);
		when(repository.buscarOrcamentoPorId(91)).thenReturn(OrcamentoResponse.builder().id(91).status("ABERTO").itens(List.of()).build());
		assertThrows(DefaultErrorException.class, () -> service.aprovarOrcamento(request));

		when(repository.buscarOrcamentoPorId(92)).thenReturn(orcamentoComItem(92, "APROVADO"));
		when(repository.buscarVendaPorOrcamento(92)).thenReturn(200);
		when(repository.buscarVendaPorId(200)).thenReturn(VendaResponse.builder().id(200).build());
		request.setId_orcamento(92);
		assertEquals(200, service.aprovarOrcamento(request).getId());

		when(repository.buscarOrcamentoPorId(93)).thenReturn(orcamentoComItem(93, "REJEITADO"));
		request.setId_orcamento(93);
		assertThrows(DefaultErrorException.class, () -> service.aprovarOrcamento(request));
	}

	@Test
	void deveBloquearVendaEnquantoHouverCaixaAnteriorPendente() {
        var criar = new CriarVendaRequest();
        criar.setCliente_nome("Ana");
        criar.setForma_pagamento("DINHEIRO");
        criar.setItens(List.of(itemRequest()));
        criar.setPagamentos(List.of(new PagamentoVendaRequest(null, "DINHEIRO", new BigDecimal("95"), null)));
        when(currentUserService.buscarIdUsuarioAtual()).thenReturn(2);
        when(repository.caixasPendentes(org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(List.of(LocalDate.of(2025, 1, 2)));

        var erro = assertThrows(DefaultErrorException.class, () -> service.criarVenda(criar));
        assertTrue(erro.getMessage().contains("Finalize o caixa de 02/01/2025"));
    }

    @Test
    void deveCriarVendaDiretaEAtualizarVenda() {
		CriarVendaRequest criar = new CriarVendaRequest();
		criar.setCliente_nome("  Ana  ");
		criar.setCliente_documento("123");
		criar.setForma_pagamento("DINHEIRO");
		criar.setItens(List.of(itemRequest()));
		criar.setPagamentos(List.of(new PagamentoVendaRequest(null, "CARTAO", new BigDecimal("95"), null)));
		VendaResponse vendaCriada = VendaResponse.builder().id(500).build();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(2);
		when(repository.inserirVendaDireta(eq("PDV"), eq("Ana"), eq("123"), eq("DINHEIRO"), eq(new BigDecimal("95.00")),
				eq(new BigDecimal("5.00")), eq(new BigDecimal("0.00")), eq(new BigDecimal("95.00")), eq(null), eq("FINALIZADA"), eq(2)))
				.thenReturn(500);
		when(repository.inserirPagamento(eq(500), eq("PAG-500"), org.mockito.ArgumentMatchers.any(LocalDateTime.class),
				eq("CARTAO_CREDITO"), eq(new BigDecimal("95.00")), eq(null))).thenReturn(501);
		when(repository.buscarVendaPorId(500)).thenReturn(vendaCriada);

		assertEquals(vendaCriada, service.criarVenda(criar));

		AtualizarVendaRequest atualizar = new AtualizarVendaRequest();
		atualizar.setId_venda(500);
		atualizar.setCliente_nome("Maria");
		atualizar.setForma_pagamento("PIX");
		atualizar.setItens(List.of(itemRequest()));
		atualizar.setPagamentos(List.of(new PagamentoVendaRequest(null, "PIX", new BigDecimal("95"), null)));
		when(repository.buscarVendaPorId(500)).thenReturn(vendaCriada, VendaResponse.builder().id(500).cliente_nome("Maria").build());
		when(repository.existePagamentoVenda(500)).thenReturn(false);
		when(repository.inserirPagamento(eq(500), eq("PAG-500"), org.mockito.ArgumentMatchers.any(LocalDateTime.class),
				eq("PIX"), eq(new BigDecimal("95.00")), eq(null))).thenReturn(502);

		assertEquals("Maria", service.atualizarVenda(atualizar).getCliente_nome());

		verify(repository).removerItensVenda(500);
		verify(repository).removerPagamentosVenda(500);
		verify(repository).atualizarVenda(eq(500), eq("Maria"), eq(null), eq("PIX"), eq(new BigDecimal("95.00")),
				eq(new BigDecimal("5.00")), eq(new BigDecimal("0.00")), eq(new BigDecimal("95.00")), eq(null));
		verify(notificacaoService).notificarAlteracao("VENDA", 500, "atualizou");
	}

	@Test
	void deveBloquearEdicaoDeVendaComPagamentoEValidarPagamento() {
		AtualizarVendaRequest atualizar = new AtualizarVendaRequest();
		atualizar.setId_venda(600);
		when(repository.buscarVendaPorId(600)).thenReturn(VendaResponse.builder().id(600).build());
		when(repository.existePagamentoVenda(600)).thenReturn(true);
		assertThrows(DefaultErrorException.class, () -> service.atualizarVenda(atualizar));

		CriarVendaRequest criar = new CriarVendaRequest();
		criar.setItens(List.of(itemRequest()));
		criar.setPagamentos(List.of(new PagamentoVendaRequest(null, "PIX", BigDecimal.ZERO, null)));
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(1);
		when(repository.inserirVendaDireta(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.isNull(), eq("FINALIZADA"), eq(1))).thenReturn(700);
		assertThrows(DefaultErrorException.class, () -> service.criarVenda(criar));
	}

	@Test
	void deveRejeitarEReabrirOrcamento() {
		RejeitarOrcamentoRequest rejeitar = new RejeitarOrcamentoRequest();
		rejeitar.setId_orcamento(30);
		rejeitar.setMotivo("Cliente desistiu");
		var aberto = OrcamentoResponse.builder()
				.id(30)
				.status("ABERTO")
				.origem_tipo("AVULSO")
				.id_ordem_servico(7)
				.observacoes("Base")
				.build();
		when(repository.buscarOrcamentoPorId(30)).thenReturn(aberto, aberto,
				OrcamentoResponse.builder().id(30).status("REJEITADO").build());

		assertEquals("REJEITADO", service.rejeitarOrcamento(rejeitar).getStatus());
		verify(repository).finalizarOsPorRejeicao(7, 30, "Cliente desistiu");
        verify(repository).rejeitarOrcamento(eq(30), contains("Cliente desistiu"));
		verify(notificacaoService).notificarAlteracao("ORCAMENTO", 30, "rejeitou");

		ReabrirOrcamentoRequest reabrir = new ReabrirOrcamentoRequest();
		reabrir.setId_orcamento(31);
		var rejeitado = OrcamentoResponse.builder()
				.id(31)
				.status("REJEITADO")
				.origem_tipo("AVULSO")
				.id_ordem_servico(8)
				.build();
		when(repository.buscarOrcamentoPorId(31)).thenReturn(rejeitado, rejeitado,
				OrcamentoResponse.builder().id(31).status("REABERTO").build());

		assertEquals("REABERTO", service.reabrirOrcamento(reabrir).getStatus());
		verify(repository).reabrirOrcamento(eq(31), eq("REABERTO"), contains("Orcamento reaberto"));
		verify(notificacaoService).notificarAlteracao("ORCAMENTO", 31, "reabriu");
	}

	@Test
	void deveValidarRejeicaoEReabertura() {
		RejeitarOrcamentoRequest rejeitar = new RejeitarOrcamentoRequest();
		rejeitar.setId_orcamento(32);
		when(repository.buscarOrcamentoPorId(32)).thenReturn(OrcamentoResponse.builder().id(32).status("APROVADO").build());
		assertThrows(DefaultErrorException.class, () -> service.rejeitarOrcamento(rejeitar));

		when(repository.buscarOrcamentoPorId(33)).thenReturn(OrcamentoResponse.builder().id(33).status("REJEITADO").build());
		rejeitar.setId_orcamento(33);
		assertEquals(33, service.rejeitarOrcamento(rejeitar).getId());

		ReabrirOrcamentoRequest reabrir = new ReabrirOrcamentoRequest();
		reabrir.setId_orcamento(34);
		when(repository.buscarOrcamentoPorId(34)).thenReturn(OrcamentoResponse.builder().id(34).status("ABERTO").build());
		assertEquals(34, service.reabrirOrcamento(reabrir).getId());

		reabrir.setId_orcamento(35);
		when(repository.buscarOrcamentoPorId(35)).thenReturn(OrcamentoResponse.builder().id(35).status("REJEITADO").origem_tipo("PDV").build());
		assertThrows(DefaultErrorException.class, () -> service.reabrirOrcamento(reabrir));
	}

	@Test
	void deveBuscarResumoEFecharCaixaComQuebra() {
		LocalDate data = LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
		List<CaixaResumoPagamentoResponse> resumo = List.of(
				CaixaResumoPagamentoResponse.builder().forma_pagamento("PIX").valor_recebido(new BigDecimal("50.00")).build(),
				CaixaResumoPagamentoResponse.builder().forma_pagamento("DINHEIRO").valor_recebido(new BigDecimal("25.50")).build());
		CaixaFechamentoResponse fechamento = CaixaFechamentoResponse.builder()
				.id(3)
				.data_referencia(data)
				.valor_quebra(new BigDecimal("4.50"))
				.build();
		when(repository.listarResumoCaixaDia(data)).thenReturn(resumo);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(4);
		when(repository.salvarFechamentoCaixa(eq(data), eq(new BigDecimal("75.50")), eq(new BigDecimal("80.00")),
				eq(new BigDecimal("4.50")), eq("sobrou"), eq(4))).thenReturn(fechamento);
		when(repository.listarItensFechamentoCaixa(3)).thenReturn(resumo);

		FecharCaixaRequest request = new FecharCaixaRequest(data, new BigDecimal("80.00"), " sobrou ");
		CaixaFechamentoResponse response = service.fecharCaixa(request);

		assertEquals(new BigDecimal("4.50"), response.getValor_quebra());
		assertEquals(resumo, response.getItens());
		verify(repository).substituirItensFechamentoCaixa(3, resumo);

		when(repository.listarResumoCaixaDia(data)).thenReturn(resumo);
		when(repository.listarFechamentosCaixa()).thenReturn(List.of(fechamento));
		assertEquals(resumo, service.buscarResumoCaixaDia().getResumo());

		FecharCaixaRequest invalido = new FecharCaixaRequest(data, new BigDecimal("-1"), null);
		assertThrows(DefaultErrorException.class, () -> service.fecharCaixa(invalido));
	}

	@Test
	void fechaSemQuebraAoConferirLiquidoMesmoComTroco() {
		LocalDate data = LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
		var resumo = List.of(CaixaResumoPagamentoResponse.builder().forma_pagamento("DINHEIRO")
				.valor_recebido(new BigDecimal("80.00")).valor_entregue(new BigDecimal("100.00"))
				.valor_troco(new BigDecimal("20.00")).build());
		when(repository.listarResumoCaixaDia(data)).thenReturn(resumo);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(1);
		when(repository.salvarFechamentoCaixa(data, new BigDecimal("80.00"), new BigDecimal("80.00"),
				new BigDecimal("0.00"), null, 1)).thenReturn(CaixaFechamentoResponse.builder().id(1).build());
		when(repository.listarItensFechamentoCaixa(1)).thenReturn(resumo);
		service.fecharCaixa(new FecharCaixaRequest(data, new BigDecimal("80.00"), null));
		verify(repository).salvarFechamentoCaixa(data, new BigDecimal("80.00"), new BigDecimal("80.00"),
				new BigDecimal("0.00"), null, 1);
	}

	private AtualizarItensOrcamentoRequest requestItens() {
		AtualizarItensOrcamentoRequest request = new AtualizarItensOrcamentoRequest();
		request.setValidade_em(LocalDate.of(2026, 4, 30));
		request.setObservacoes(" Nova observacao ");
		request.setItens(List.of(itemRequest()));
		return request;
	}

	private OrcamentoItemRequest itemRequest() {
		return new OrcamentoItemRequest(" produto ", 1, null, " Item ", new BigDecimal("2"),
				new BigDecimal("50.00"), new BigDecimal("5"), BigDecimal.ZERO, null);
	}

	private OrcamentoResponse orcamentoComItem(int id, String status) {
		return OrcamentoResponse.builder()
				.id(id)
				.origem_tipo("PDV")
				.cliente_nome("Cliente")
				.cliente_documento("123")
				.status(status)
				.subtotal(new BigDecimal("95.00"))
				.total_desconto(new BigDecimal("5.00"))
				.total_acrescimo(new BigDecimal("0.00"))
				.total_geral(new BigDecimal("95.00"))
				.itens(List.of(OrcamentoItemResponse.builder()
						.tipo_item("PRODUTO")
						.descricao("Item")
						.quantidade(BigDecimal.ONE)
						.valor_unitario(new BigDecimal("95.00"))
						.valor_total(new BigDecimal("95.00"))
						.build()))
				.build();
	}
}
