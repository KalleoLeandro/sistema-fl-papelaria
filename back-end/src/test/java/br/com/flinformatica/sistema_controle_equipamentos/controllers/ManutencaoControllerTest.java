package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.ManutencaoService;

class ManutencaoControllerTest {

	private ManutencaoService manutencaoService;
	private ManutencaoController controller;

	@BeforeEach
	void setUp() {
		manutencaoService = mock(ManutencaoService.class);
		controller = new ManutencaoController(manutencaoService);
	}

	@Test
	void deveDelegarFluxosDeManutencaoAoServico() {
		CadastrarManutencaoRequest cadastro = new CadastrarManutencaoRequest();
		AtualizarManutencaoRequest atualizacao = new AtualizarManutencaoRequest();
		StatusRequest statusRequest = new StatusRequest();
		statusRequest.setMotivo_cancelamento("cancelado");
		ManutencaoResponse response = new ManutencaoResponse();

		when(manutencaoService.listarPorPagina(10, 1, 5)).thenReturn(Map.of("data", java.util.List.of()));
		when(manutencaoService.buscarPorId(5)).thenReturn(response);

		assertEquals(HttpStatus.CREATED, controller.cadastrar(cadastro).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorPagina(10, 1, 5).getStatusCode());
		assertEquals(response, controller.buscarPorId(5).getBody());
		assertEquals(HttpStatus.NO_CONTENT, controller.atualizar(atualizacao).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.alterarStatus(5, 3, statusRequest).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.excluirPorId(5).getStatusCode());

		verify(manutencaoService).cadastrar(cadastro);
		verify(manutencaoService).atualizar(atualizacao);
		verify(manutencaoService).alterarStatus(5, 3, "cancelado");
		verify(manutencaoService).excluir(5);
	}
}
