package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtendimentoService;

class AntendimentoControllerTest {

	private AtendimentoService atendimentoService;
	private AntendimentoController controller;

	@BeforeEach
	void setUp() {
		atendimentoService = mock(AtendimentoService.class);
		controller = new AntendimentoController(atendimentoService);
	}

	@Test
	void deveDelegarFluxosDeAtendimentoAoServico() {
		CadastrarAtendimentoRequest cadastro = new CadastrarAtendimentoRequest();
		AtualizarAtendimentoRequest atualizacao = new AtualizarAtendimentoRequest();
		StatusRequest statusRequest = new StatusRequest();
		statusRequest.setMotivo_cancelamento("motivo");
		AtendimentoResponse response = new AtendimentoResponse();

		when(atendimentoService.listarPorPagina(10, 1, 3)).thenReturn(Map.of("data", java.util.List.of()));
		when(atendimentoService.buscarPorId(3)).thenReturn(response);

		assertEquals(HttpStatus.CREATED, controller.cadastrar(cadastro).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorPagina(10, 1, 3).getStatusCode());
		assertEquals(response, controller.buscarPorId(3).getBody());
		assertEquals(HttpStatus.NO_CONTENT, controller.atualizar(atualizacao).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.alterarStatus(3, 2, statusRequest).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.excluirPorId(3).getStatusCode());

		verify(atendimentoService).cadastrar(cadastro);
		verify(atendimentoService).atualizar(atualizacao);
		verify(atendimentoService).alterarStatus(3, 2, "motivo");
		verify(atendimentoService).excluir(3);
	}
}
