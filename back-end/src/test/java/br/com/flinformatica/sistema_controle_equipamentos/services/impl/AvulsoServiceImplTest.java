package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;

@ExtendWith(MockitoExtension.class)
class AvulsoServiceImplTest {

	@Mock
	private AvulsoRepository repository;
	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private ClienteService clienteService;
	@Mock
	private EmpresaRepository empresaRepository;
	@Mock
	private NotificacaoService notificacaoService;

	private AvulsoServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AvulsoServiceImpl(repository, currentUserService, clienteService, empresaRepository, notificacaoService);
		lenient().when(clienteService.buscarPorDocumento(anyString()))
				.thenReturn(ClienteResponse.builder().id(12).build());
	}

    @Test
    void cadastroNaoGeraRecebimentosMesmoComCamposLegados() {
        var request = requestCadastro(); request.setForma_pagamento("PIX");
        request.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("100.00"),null)));
        service.cadastrar(request);
        assertEquals(null, request.getForma_pagamento());
        verify(repository, never()).removerPagamentosAvulso(any(Integer.class));
        verify(repository, never()).inserirPagamentoAvulso(any(Integer.class), any(), any(), any(), any(), any());
    }
    @Test
    void concluirRegistraMultiplosPagamentosETroco() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(100).build());
        when(repository.inserirPagamentoAvulso(eq(88), eq(null), any(), anyString(), any(), any())).thenReturn(7);
        service.concluir(88, recebimento());
        verify(repository).inserirPagamentoAvulso(eq(88), eq(null), any(), eq("PIX"), eq(new BigDecimal("70.00")), eq(null));
        verify(repository).inserirPagamentoAvulso(eq(88), eq(null), any(), eq("DINHEIRO"), eq(new BigDecimal("30.00")), eq(null));
        verify(repository).registrarTrocoPagamento(7, new BigDecimal("20.00"));
        verify(repository).salvarFormaPagamento(88,"MULTIPLO");
        verify(repository).alterarStatus(eq(88), eq(6), eq(""), anyString());
    }

	@Test
	void naoDeveSalvarPessoaJuridicaNaTabelaClientes() {
		CadastrarAvulsoRequest request = requestCadastro();
		request.setTipo_pessoa("j");
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(9);
		when(empresaRepository.salvarOuAtualizarClienteAvulso(request, 9)).thenReturn(21);
		when(repository.cadastrar(request, 9, null, 21)).thenReturn(46);

		service.cadastrar(request);

		verify(clienteService, never()).salvarOuAtualizar(any(ClienteResponse.class));
		verify(empresaRepository).salvarOuAtualizarClienteAvulso(request, 9);
	}

	@Test
	void deveAtualizarComJustificativaENotificar() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 8, 0);
		AtualizarAvulsoRequest request = requestAtualizacao();
		request.setData_inicio(inicio.plusHours(1));
		request.setJustificativa_alteracao_data("Agenda do cliente");
		when(repository.buscarPorId(77)).thenReturn(AvulsoResponse.builder()
				.id(77)
				.data_inicio(inicio)
				.observacoes("Historico")
				.build());

		service.atualizar(request);

		assertTrue(request.getObservacoes().contains("Historico"));
		assertTrue(request.getObservacoes().contains("Agenda do cliente"));
		verify(repository).atualizar(request, 12, null);
		verify(repository, never()).removerPagamentosAvulso(77);
		verify(notificacaoService).notificarAlteracao("AVULSO", 77, "atualizou");
	}

	@Test
	void deveBloquearAtualizacaoDeDataSemJustificativa() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 8, 0);
		AtualizarAvulsoRequest request = requestAtualizacao();
		request.setData_inicio(inicio.plusHours(1));
		request.setJustificativa_alteracao_data(" ");
		when(repository.buscarPorId(77)).thenReturn(AvulsoResponse.builder().data_inicio(inicio).build());

		assertThrows(DefaultErrorException.class, () -> service.atualizar(request));
		verify(repository, never()).atualizar(eq(request), any(), any());
	}

	@Test
	void deveDelegarListagensBuscaEExclusao() {
		Map<String, Object> resultado = Map.of("total", 1);
		AvulsoResponse response = AvulsoResponse.builder().id(2).build();
		when(repository.listarPorPagina(10, 1)).thenReturn(resultado);
		when(repository.listarPorAtributoEPagina(10, 1, "Ana", "nome")).thenReturn(resultado);
		when(repository.buscarPorId(2)).thenReturn(response);

		assertEquals(resultado, service.listarPorPagina(10, 1));
		assertEquals(resultado, service.listarPorAtributoEPagina(10, 1, "Ana", "nome"));
		assertEquals(response, service.buscarPorId(2));
		service.excluir(2);

		verify(repository).excluir(2);
	}

	@Test
	void deveAlterarStatusEValidarStatusInvalido() {
		when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().observacoes("Aberto").build());

		service.alterarStatus(88, 3, null);

		verify(repository).alterarStatus(eq(88), eq(3), eq(null), contains("FINALIZADO"));
		verify(notificacaoService).notificarAlteracao("AVULSO", 88, "alterou o status de");
		assertThrows(DefaultErrorException.class, () -> service.alterarStatus(88, 7, null));
		verify(repository, never()).alterarStatus(eq(88), eq(7), eq(null), anyString());
	}

    @Test
    void deveAssumirExecutorAutenticadoAoIniciarPeloQuadro() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(1).build());
        when(currentUserService.buscarUsuarioAtual()).thenReturn(
            br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse.builder().id(9).nome("Tecnico").build());
        service.moverNoQuadro(88, 2, "");
        verify(repository).atribuirExecutor(88, 9, "Tecnico");
        verify(repository).alterarStatus(eq(88), eq(2), eq(""), contains("EM ATENDIMENTO"));
    }
    @Test
    void naoDeveReatribuirExecutorEmOutrosStatus() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(2).build());
        service.moverNoQuadro(88, 3, "");
        verify(currentUserService, never()).buscarUsuarioAtual();
    }
    @Test
    void naoDeveAlterarOrdemAoSoltarNaMesmaColuna() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(2).build());
        service.moverNoQuadro(88, 2, "");
        verify(repository, never()).alterarStatus(any(Integer.class), any(Integer.class), anyString(), anyString());
        verify(currentUserService, never()).buscarUsuarioAtual();
    }
    @Test
    void deveExigirMotivoParaCancelarPeloQuadro() {
        assertThrows(DefaultErrorException.class, () -> service.moverNoQuadro(88, 4, " "));
        verify(repository, never()).buscarPorId(88);
    }
    @Test
    void devePermitirCadastroSemExecutor() {
        var request = requestCadastro();
        request.setExecutores(null);
        service.cadastrar(request);
        assertEquals("[]", request.getExecutores());
    }

    @org.junit.jupiter.api.AfterEach
    void limparAutenticacao() { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }

    private void autenticar(String perfil) {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("tecnico", null,
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + perfil))));
    }
    @Test
    void userNaoPodeConcluirPeloQuadro() {
        autenticar("USER");
        var erro = assertThrows(DefaultErrorException.class, () -> service.moverNoQuadro(88, 6, ""));
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, erro.getStatus());
        verify(repository, never()).buscarPorId(88);
    }
    @Test
    void userNaoPodeConcluirPeloEndpointAntigo() {
        autenticar("USER");
        var erro = assertThrows(DefaultErrorException.class, () -> service.alterarStatus(88, 6, ""));
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, erro.getStatus());
        verify(repository, never()).buscarPorId(88);
    }
    @Test
    void userNaoPodeCriarDiretamenteComoConcluida() {
        autenticar("USER");
        var request = requestCadastro(); request.setStatus_atendimento(6);
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN,
            assertThrows(DefaultErrorException.class, () -> service.cadastrar(request)).getStatus());
    }
    @Test
    void userPodeFinalizarECancelarPeloQuadro() {
        autenticar("USER");
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(2).build());
        service.moverNoQuadro(88, 3, "");
        service.moverNoQuadro(88, 4, "Cliente desistiu");
        verify(repository).alterarStatus(eq(88), eq(3), eq(""), anyString());
        verify(repository).alterarStatus(eq(88), eq(4), eq("Cliente desistiu"), anyString());
    }
    @Test
    void outrosPerfisPodemConcluirSomenteComRecebimento() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(100).build());
        for (String perfil : List.of("ADMIN", "DEV", "COMERCIAL")) {
            autenticar(perfil); service.concluir(88, recebimento());
        }
        verify(repository, org.mockito.Mockito.times(3)).alterarStatus(eq(88), eq(6), eq(""), anyString());
    }
    @Test
    void nenhumaRotaDeStatusPodeConcluirDiretamente() {
        autenticar("ADMIN");
        assertThrows(DefaultErrorException.class, () -> service.moverNoQuadro(88,6,""));
        assertThrows(DefaultErrorException.class, () -> service.alterarStatus(88,6,""));
        var cadastro = requestCadastro(); cadastro.setStatus_atendimento(6);
        assertThrows(DefaultErrorException.class, () -> service.cadastrar(cadastro));
        verify(repository, never()).buscarPorId(88);
    }
    @Test
    void userNaoPodeConcluirMesmoComRecebimento() {
        autenticar("USER");
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN,
            assertThrows(DefaultErrorException.class, () -> service.concluir(88,recebimento())).getStatus());
        verify(repository, never()).bloquear(88);
    }
    @Test
    void exigeFinalizadoAntesDeConcluirInclusiveSemValor() {
        for(int status : List.of(1,2,4,5,6)) {
            when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(status).total(100).build());
            assertEquals(org.springframework.http.HttpStatus.CONFLICT,
                assertThrows(DefaultErrorException.class, () -> service.concluir(88,recebimento())).getStatus());
        }
        verify(repository, never()).removerPagamentosAvulso(88);
    }
    @Test
    void pagamentoInsuficienteOuExcedenteSemDinheiroNaoConclui() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(100).build());
        var req = recebimento();
        req.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("90.00"),null)));
        assertThrows(DefaultErrorException.class, () -> service.concluir(88,req));
        req.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("120.00"),null)));
        assertThrows(DefaultErrorException.class, () -> service.concluir(88,req));
        req.setPagamentos(List.of(new PagamentoVendaRequest(null,"INVALIDO",new BigDecimal("100.00"),null)));
        assertThrows(DefaultErrorException.class, () -> service.concluir(88,req));
        verify(repository, never()).removerPagamentosAvulso(88);
    }
    @Test
    void totalAlteradoDuranteRecebimentoExigeNovaConferencia() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(150).build());
        assertThrows(DefaultErrorException.class, () -> service.concluir(88,recebimento()));
        verify(repository, never()).removerPagamentosAvulso(88);
    }
    @Test
    void concluirOrdemGratuitaExigeConfirmacaoMasNaoPagamento() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(0).build());
        var req = recebimento();req.setTotal_esperado(BigDecimal.ZERO);req.setPagamentos(List.of());
        service.concluir(88,req);
        verify(repository).alterarStatus(eq(88),eq(6),eq(""),anyString());
        verify(repository, never()).inserirPagamentoAvulso(any(Integer.class),any(),any(),any(),any(),any());
    }
    @Test
    void descontoEObservacoesSaoGravadosComPagamento() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(100).build());
        var req=recebimento(); req.setDesconto(new BigDecimal("10.00")); req.setObservacoes("Entrega no balcao");
        req.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("90.00"),null)));
        service.concluir(88,req);
        verify(repository).salvarDadosRecebimento(88,new BigDecimal("10.00"),"Entrega no balcao");
        verify(repository).inserirPagamentoAvulso(eq(88),eq(null),any(),eq("PIX"),eq(new BigDecimal("90.00")),eq(null));
    }
    @Test
    void descontoInvalidoNaoAlteraRecebimentos() {
        when(repository.buscarPorId(88)).thenReturn(AvulsoResponse.builder().status_atendimento(3).total(100).build());
        var req=recebimento();req.setDesconto(new BigDecimal("101.00"));
        assertThrows(DefaultErrorException.class,()->service.concluir(88,req));
        verify(repository,never()).removerPagamentosAvulso(88);
    }
    private br.com.flinformatica.sistema_controle_equipamentos.models.requests.ConcluirAvulsoRequest recebimento() {
        var req = new br.com.flinformatica.sistema_controle_equipamentos.models.requests.ConcluirAvulsoRequest();
        req.setTotal_esperado(new BigDecimal("100.00"));
        req.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("70.00"),null),
            new PagamentoVendaRequest(null,"DINHEIRO",new BigDecimal("50.00"),null)));
        return req;
    }

	private CadastrarAvulsoRequest requestCadastro() {
		CadastrarAvulsoRequest request = new CadastrarAvulsoRequest();
		request.setNome_cliente("Cliente A");
		request.setTipo_pessoa("f");
		request.setCpf_cnpj("123");
		request.setData_inicio(LocalDateTime.of(2026, 4, 6, 8, 0));
		request.setData_fim(LocalDateTime.of(2026, 4, 6, 9, 0));
		request.setTotal(10.0);
		request.setObservacoes("Observacao inicial");
		return request;
	}

	private AtualizarAvulsoRequest requestAtualizacao() {
		AtualizarAvulsoRequest request = new AtualizarAvulsoRequest();
		request.setId(77);
		request.setNome_cliente("Cliente A");
		request.setCpf_cnpj("123");
		request.setForma_pagamento("PIX");
		request.setTotal(10.0);
		request.setObservacoes("Observacao nova");
		return request;
	}
}
