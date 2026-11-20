package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.AvulsoService;

class AvulsoControllerTest {

	private AvulsoService avulsoService;
	private AvulsoController controller;

	@BeforeEach
	void setUp() {
		avulsoService = mock(AvulsoService.class);
		controller = new AvulsoController(avulsoService);
	}

	@Test
	void deveDelegarFluxosDeAvulsoAoServico() {
		CadastrarAvulsoRequest cadastro = new CadastrarAvulsoRequest();
		AtualizarAvulsoRequest atualizacao = new AtualizarAvulsoRequest();
		StatusRequest statusRequest = new StatusRequest();
		statusRequest.setMotivo_cancelamento("cliente desistiu");
		AvulsoResponse response = new AvulsoResponse();

		when(avulsoService.listarPorPagina(10, 1, new br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem(null, null))).thenReturn(Map.of("data", java.util.List.of()));
		when(avulsoService.listarPorAtributoEPagina(10, 1, "abc", "nome", new br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem(null, null)))
				.thenReturn(Map.of("data", java.util.List.of("abc")));
		when(avulsoService.buscarPorId(2)).thenReturn(response);

		assertEquals(HttpStatus.CREATED, controller.cadastrar(cadastro).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorPagina(10, 1, null, null).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorAtributoEPagina(10, 1, "abc", "nome", null, null).getStatusCode());
		assertEquals(response, controller.buscarPorId(2).getBody());
		assertEquals(HttpStatus.NO_CONTENT, controller.atualizar(atualizacao).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.alterarStatus(2, 4, statusRequest).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.excluirPorId(2).getStatusCode());

		verify(avulsoService).cadastrar(cadastro);
		verify(avulsoService).atualizar(atualizacao);
		verify(avulsoService).alterarStatus(2, 4, "cliente desistiu");
		verify(avulsoService).excluir(2);
	}
}
