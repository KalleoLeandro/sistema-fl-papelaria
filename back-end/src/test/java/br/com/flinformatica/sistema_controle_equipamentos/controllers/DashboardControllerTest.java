package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.services.DashboardService;

class DashboardControllerTest {

	private DashboardService dashboardService;
	private DashboardController controller;

	@BeforeEach
	void setUp() {
		dashboardService = mock(DashboardService.class);
		controller = new DashboardController(dashboardService);
	}

	@Test
	void deveRetornarDadosDeTodosOsIndicadores() {
		when(dashboardService.retornarLucrosMes()).thenReturn(Map.of("valor", 1));
		when(dashboardService.retornarLucrosAno()).thenReturn(Map.of("valor", 2));
		when(dashboardService.retornarContratosEncerrando()).thenReturn(Map.of("valor", 3));
		when(dashboardService.retornarTotalChamadosCancelados()).thenReturn(Map.of("valor", 4));
		when(dashboardService.retornarTotalChamadosMes()).thenReturn(Map.of("valor", 5));
		when(dashboardService.retornarTotalChamadosAtrasados()).thenReturn(Map.of("valor", 6));
		when(dashboardService.retornarTotalChamadosAtendidosPorMim()).thenReturn(Map.of("valor", 7));
		when(dashboardService.retornarTotalLucrosPorMes()).thenReturn(List.of(new LucroDTO()));
		when(dashboardService.retornarQuantidadeAtendimentosPorTipo()).thenReturn(List.of(new TipoAtendimentoDTO()));
		when(dashboardService.retornarContratosCalendario()).thenReturn(List.of(new ContratoCalendarioDTO()));
		when(dashboardService.retornarAgendaEventos()).thenReturn(List.of(new AgendaEventoDTO()));

		assertEquals(HttpStatus.OK, controller.retornarLucrosDoMes().getStatusCode());
		assertEquals(1, controller.retornarLucrosDoMes().getBody().get("valor"));
		assertEquals(2, controller.retornarLucrosDoAno().getBody().get("valor"));
		assertEquals(3, controller.retornarContratosEncerrando().getBody().get("valor"));
		assertEquals(4, controller.retornarChamadosCancelados().getBody().get("valor"));
		assertEquals(5, controller.retornarTotalChamadosMes().getBody().get("valor"));
		assertEquals(6, controller.retornarChamadosAtrasados().getBody().get("valor"));
		assertEquals(7, controller.retornarChamadosAtendidosPorMim().getBody().get("valor"));
		assertEquals(1, controller.retornarTotalPorMes(false).getBody().size());
		assertEquals(1, controller.retornarProporcaoAtendimento(false).getBody().size());
		when(dashboardService.retornarChamadosPorMesDoUsuario()).thenReturn(List.of(new LucroDTO()));
		when(dashboardService.retornarAtendimentosPorTipoDoUsuario()).thenReturn(List.of(new TipoAtendimentoDTO()));
		assertEquals(1, controller.retornarTotalPorMes(true).getBody().size());
		assertEquals(1, controller.retornarProporcaoAtendimento(true).getBody().size());
		assertEquals(1, controller.retornarContratosCalendario().getBody().size());
		assertEquals(1, controller.retornarAgendaEventos().getBody().size());
	}
}
