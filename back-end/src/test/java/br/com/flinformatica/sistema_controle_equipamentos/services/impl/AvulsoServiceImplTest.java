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
	void deveCadastrarNormalizandoCartaoERegistrandoPagamentoUnico() {
		CadastrarAvulsoRequest request = requestCadastro();
		request.setForma_pagamento("CARTAO");
		request.setTotal(150.0);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(9);
		when(repository.cadastrar(request, 9, 12, null)).thenReturn(44);

		assertEquals(44, service.cadastrar(request));

		assertEquals("CARTAO_CREDITO", request.getForma_pagamento());
		assertTrue(request.getObservacoes().contains("Registro aberto"));
		verify(repository).removerPagamentosAvulso(44);
		verify(repository).inserirPagamentoAvulso(eq(44), eq(null), any(LocalDateTime.class),
				eq("CARTAO_CREDITO"), eq(new BigDecimal("150.00")), eq(null));
		verify(clienteService, never()).salvarOuAtualizar(any(ClienteResponse.class));
	}

	@Test
	void deveCadastrarPagamentosMultiplosLimitadosAoTotal() {
		CadastrarAvulsoRequest request = requestCadastro();
		request.setForma_pagamento("MULTIPLO");
		request.setTotal(100.0);
		request.setPagamentos(List.of(
				new PagamentoVendaRequest(LocalDateTime.of(2026, 4, 6, 9, 0), "PIX", new BigDecimal("70.00"), " pago "),
				new PagamentoVendaRequest(null, "DINHEIRO", new BigDecimal("50.00"), null),
				new PagamentoVendaRequest(null, "BOLETO", BigDecimal.ZERO, null)));
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(9);
		when(repository.cadastrar(request, 9, 12, null)).thenReturn(45);

		service.cadastrar(request);

		verify(repository).inserirPagamentoAvulso(eq(45), eq(null), eq(LocalDateTime.of(2026, 4, 6, 9, 0)),
				eq("PIX"), eq(new BigDecimal("70.00")), eq("pago"));
		verify(repository).inserirPagamentoAvulso(eq(45), eq(null), any(LocalDateTime.class),
				eq("DINHEIRO"), eq(new BigDecimal("30.00")), eq(null));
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
		verify(repository).removerPagamentosAvulso(77);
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
		assertThrows(DefaultErrorException.class, () -> service.alterarStatus(88, 6, null));
		verify(repository, never()).alterarStatus(eq(88), eq(6), eq(null), anyString());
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
