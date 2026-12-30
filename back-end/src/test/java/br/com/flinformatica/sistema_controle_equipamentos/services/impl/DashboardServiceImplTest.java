package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import br.com.flinformatica.sistema_controle_equipamentos.services.GoogleCalendarSync;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.DashboardRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;

class DashboardServiceImplTest {

	private DashboardRepository dashboardRepository;
	private LoginRepository loginRepository;
	private DashboardServiceImpl service;

	@BeforeEach
	void setUp() {
		dashboardRepository = mock(DashboardRepository.class);
		loginRepository = mock(LoginRepository.class);
		service = new DashboardServiceImpl(dashboardRepository, org.mockito.Mockito.mock(GoogleCalendarSync.class), loginRepository);
	}

	@AfterEach
	void cleanUp() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void deveRetornarIndicadoresBasicos() {
		when(dashboardRepository.retornarLucrosDoMes()).thenReturn(100.0);
		when(dashboardRepository.retornarLucrosDoAno()).thenReturn(1000.0);
		when(dashboardRepository.retornarContratosAcabando()).thenReturn(3);
		when(dashboardRepository.retornarTotalCancelados()).thenReturn(4);
		when(loginRepository.buscarPorLogin("joao")).thenReturn(ExecutorResponse.builder().nome("Joao").build());
		when(dashboardRepository.retornarTotalChamadosMesPorExecutor("Joao")).thenReturn(5);
		when(dashboardRepository.retornarTotalChamadosAtrasadosPorExecutor("Joao")).thenReturn(6);
		when(dashboardRepository.retornarTotalChamadosFinalizadosPorExecutor("Joao")).thenReturn(7);
		when(dashboardRepository.retornarContratosCalendario()).thenReturn(List.of(new ContratoCalendarioDTO()));
		when(dashboardRepository.retornarAgendaEventos()).thenReturn(List.of(new AgendaEventoDTO()));

		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("joao", "x", List.of(() -> "ROLE_USER")));

		assertEquals(100.0, service.retornarLucrosMes().get("lucro"));
		assertEquals(1000.0, service.retornarLucrosAno().get("lucro"));
		assertEquals(3, service.retornarContratosEncerrando().get("total"));
		assertEquals(4, service.retornarTotalChamadosCancelados().get("total"));
		assertEquals(5, service.retornarTotalChamadosMes().get("total"));
		assertEquals(6, service.retornarTotalChamadosAtrasados().get("total"));
		assertEquals(7, service.retornarTotalChamadosAtendidosPorMim().get("total"));
		assertEquals(1, service.retornarContratosCalendario().size());
		assertEquals(1, service.retornarAgendaEventos().size());
	}

	@Test
	void deveAlternarEntreConsultasDeAdminEExecutor() {
		when(dashboardRepository.retornarTotalPorMes()).thenReturn(List.of(new LucroDTO()));
		when(dashboardRepository.retornarQuantidadeAtendimentoPorTipo()).thenReturn(List.of(new TipoAtendimentoDTO()));
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("admin", "x", List.of(() -> "ROLE_ADMIN")));

		assertEquals(1, service.retornarTotalLucrosPorMes().size());
		assertEquals(1, service.retornarQuantidadeAtendimentosPorTipo().size());

		when(loginRepository.buscarPorLogin("joao")).thenReturn(ExecutorResponse.builder().nome("Joao").build());
		when(dashboardRepository.retornarTotalChamadosPorMesPorExecutor("Joao")).thenReturn(List.of(new LucroDTO()));
		when(dashboardRepository.retornarQuantidadeAtendimentoPorTipoPorExecutor("Joao")).thenReturn(List.of(new TipoAtendimentoDTO()));
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("joao", "x", List.of(() -> "ROLE_USER")));

		assertEquals(1, service.retornarTotalLucrosPorMes().size());
		assertEquals(1, service.retornarQuantidadeAtendimentosPorTipo().size());
	}

	@Test
	void devePreencherDiasEMesesSemFaturamento() {
		var inicio = java.time.LocalDate.of(2026, 1, 30);
		var fimDiario = java.time.LocalDate.of(2026, 2, 1);
		when(dashboardRepository.retornarReceitasPorPeriodo(inicio, fimDiario, true))
				.thenReturn(List.of(new LucroDTO("2026-01-31", 50.0)));
		assertEquals(List.of(new LucroDTO("2026-01-30", 0.0), new LucroDTO("2026-01-31", 50.0), new LucroDTO("2026-02-01", 0.0)),
				service.retornarFaturamentoPorPeriodo(inicio, fimDiario));

		// 62 dias ainda e diario; 63 passa a mensal.
		assertEquals(62, service.retornarFaturamentoPorPeriodo(inicio, inicio.plusDays(61)).size());
		var fimMensal = inicio.plusDays(62);
		when(dashboardRepository.retornarReceitasPorPeriodo(inicio, fimMensal, false))
				.thenReturn(List.of(new LucroDTO("2026-03", 80.0)));
		assertEquals(List.of(new LucroDTO("2026-01", 0.0), new LucroDTO("2026-02", 0.0), new LucroDTO("2026-03", 80.0), new LucroDTO("2026-04", 0.0)),
				service.retornarFaturamentoPorPeriodo(inicio, fimMensal));
	}

	@Test
	void deveRecusarPeriodoInvalido() {
		var inicio = java.time.LocalDate.of(2026, 1, 1);
		var erro = br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException.class;
		org.junit.jupiter.api.Assertions.assertThrows(erro, () -> service.retornarFaturamentoPorPeriodo(inicio, inicio.minusDays(1)));
		org.junit.jupiter.api.Assertions.assertThrows(erro, () -> service.retornarFaturamentoPorPeriodo(inicio, inicio.plusYears(10)));
	}

	@Test
	void deveUsarPrincipalQuandoNaoEncontrarExecutor() {
		when(dashboardRepository.retornarTotalChamadosMesPorExecutor("joao")).thenReturn(8);
		when(loginRepository.buscarPorLogin("joao")).thenThrow(new RuntimeException("falha"));
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("joao", "x", List.of(() -> "ROLE_USER")));

		assertEquals(8, service.retornarTotalChamadosMes().get("total"));
	}
}
