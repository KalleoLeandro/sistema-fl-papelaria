package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.EquipamentoService;

class EquipamentoControllerTest {

	private EquipamentoService equipamentoService;
	private EquipamentoController controller;

	@BeforeEach
	void setUp() {
		equipamentoService = mock(EquipamentoService.class);
		controller = new EquipamentoController(equipamentoService);
	}

	@Test
	void deveDelegarFluxosDeEquipamentoAoServico() {
		CadastrarEquipamentoRequest cadastro = new CadastrarEquipamentoRequest();
		AtualizarEquipamentoRequest atualizacao = new AtualizarEquipamentoRequest();
		EquipamentoResponse response = new EquipamentoResponse();

		when(equipamentoService.listarPorPagina(10, 1, 8)).thenReturn(Map.of("data", java.util.List.of()));
		when(equipamentoService.buscarPorId(8)).thenReturn(response);

		assertEquals(HttpStatus.CREATED, controller.cadastrar(cadastro).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorPagina(10, 1, 8).getStatusCode());
		assertEquals(response, controller.buscarPorId(8).getBody());
		assertEquals(HttpStatus.NO_CONTENT, controller.atualizar(atualizacao).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.excluirPorId(8).getStatusCode());

		verify(equipamentoService).cadastrar(cadastro);
		verify(equipamentoService).atualizar(atualizacao);
		verify(equipamentoService).excluir(8);
	}
}
