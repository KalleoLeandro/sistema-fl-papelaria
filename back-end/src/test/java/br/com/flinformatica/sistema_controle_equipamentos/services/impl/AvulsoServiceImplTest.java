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
		service = new AvulsoServiceImpl(repository, currentUserService, clienteService, empresaRepository, notificacaoService, org.mockito.Mockito.mock(br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService.class), org.mockito.Mockito.mock(br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService.class));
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
	void vinculaEmpresaExistenteSemAlterarCadastro() {
        AtualizarAvulsoRequest request = requestAtualizacao();
        request.setTipo_pessoa("j");
        request.setCodigo_cliente(54);
        when(repository.buscarPorId(77)).thenReturn(AvulsoResponse.builder().id(77).build());
        when(empresaRepository.existePorCodigo(54)).thenReturn(true);
        service.atualizar(request);
        verify(repository).atualizar(request, null, 54);
    }

    @Test
    void vinculaClientePorCodigoSemDocumento() {
        AtualizarAvulsoRequest request = requestAtualizacao();
        request.setTipo_pessoa("f");
        request.setCodigo_cliente(54);
        request.setCpf_cnpj(null);
        when(repository.buscarPorId(77)).thenReturn(AvulsoResponse.builder().id(77).build());
        when(clienteService.buscarPorId(54)).thenReturn(ClienteResponse.builder().id(54).build());
        service.atualizar(request);
        verify(repository).atualizar(request, 54, null);
        verify(clienteService, never()).salvarOuAtualizar(any(ClienteResponse.class));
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
	void deveEditarLaudoSemPerderSegundosOuExigirJustificativa() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 8, 15, 42);
		AtualizarAvulsoRequest request = requestAtualizacao();
		request.setData_inicio(inicio.withSecond(0));
		request.setLaudo_tecnico("Falha na fonte");
		when(repository.buscarPorId(77)).thenReturn(AvulsoResponse.builder()
				.id(77).data_inicio(inicio).build());

		service.atualizar(request);

		assertEquals(inicio, request.getData_inicio());
		assertEquals(null, request.getData_fim());
		verify(repository).atualizar(request, 12, null);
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
		when(repository.listarPorPagina(10, 1, null)).thenReturn(resultado);
		when(repository.listarPorAtributoEPagina(10, 1, "Ana", "nome", null)).thenReturn(resultado);
		when(repository.buscarPorId(2)).thenReturn(response);

		assertEquals(resultado, service.listarPorPagina(10, 1, null));
		assertEquals(resultado, service.listarPorAtributoEPagina(10, 1, "Ana", "nome", null));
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






    @Test void recebimentoDiretoDaOsFoiDesativado(){
        autenticar("ADMIN");
        assertEquals(org.springframework.http.HttpStatus.CONFLICT,assertThrows(DefaultErrorException.class,()->service.concluir(88,recebimento())).getStatus());
        org.mockito.Mockito.verifyNoInteractions(repository);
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
