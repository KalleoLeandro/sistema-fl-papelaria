package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.time.LocalDateTime;
import br.com.flinformatica.sistema_controle_equipamentos.services.GoogleCalendarSync;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ServicoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AgendamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ClienteRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EquipamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ServicoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;

@ExtendWith(MockitoExtension.class)
class DelegatingServicesImplTest {

	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private NotificacaoService notificacaoService;
	@Mock
	private AgendamentoRepository agendamentoRepository;
	@Mock
	private EmpresaRepository empresaRepository;
	@Mock
	private ClienteRepository clienteRepository;
	@Mock
	private EquipamentoRepository equipamentoRepository;
	@Mock
	private ServicoRepository servicoRepository;

	@Test
	void deveCobrirFluxosBasicosDeAgendamento() {
		GoogleCalendarSync googleCalendar = org.mockito.Mockito.mock(GoogleCalendarSync.class);
		AgendamentoServiceImpl service = new AgendamentoServiceImpl(agendamentoRepository, googleCalendar, currentUserService, notificacaoService);
		CadastrarAgendamentoRequest cadastrar = new CadastrarAgendamentoRequest();
		AtualizarAgendamentoRequest atualizar = new AtualizarAgendamentoRequest();
		atualizar.setId(12);
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 23, 10, 0);
        cadastrar.setTitulo("Visita");
        cadastrar.setTipo_tarefa("Visita");
        cadastrar.setData_agendamento(inicio);
        atualizar.setTitulo("Visita");
        atualizar.setTipo_tarefa("Visita");
        atualizar.setData_agendamento(inicio);
		AgendamentoResponse response = new AgendamentoResponse();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(3);
		when(agendamentoRepository.listarPorPagina(10, 1)).thenReturn(Map.of("total", 1));
		response.setGoogle_event_id("sce123");
        when(agendamentoRepository.cadastrar(cadastrar, 3)).thenReturn(12);
        when(agendamentoRepository.buscarPorId(12)).thenReturn(response);
        when(agendamentoRepository.bloquear(12)).thenReturn(response);

		service.cadastrar(cadastrar);
		assertEquals(Map.of("total", 1), service.listarPorPagina(10, 1));
		assertEquals(response, service.buscarPorId(12));
		service.atualizar(atualizar);
		service.excluir(12);

		verify(agendamentoRepository).cadastrar(cadastrar, 3);
		verify(agendamentoRepository).atualizar(atualizar);
		verify(agendamentoRepository).excluir(12);
		verify(notificacaoService).notificarAlteracao("AGENDAMENTO", 12, "atualizou");
        assertEquals(inicio.plusHours(1), cadastrar.getData_fim());
        verify(googleCalendar, org.mockito.Mockito.times(2)).pendente("sce123", false);
        verify(googleCalendar).pendente("sce123", true);
	}

	@Test
	void deveCobrirFluxosBasicosDeEmpresa() {
		EmpresaServiceImpl service = new EmpresaServiceImpl(
				empresaRepository, clienteRepository, currentUserService, notificacaoService);
		CadastrarEmpresaRequest cadastrar = new CadastrarEmpresaRequest();
		AtualizarEmpresaRequest atualizar = new AtualizarEmpresaRequest();
		atualizar.setId(20);
		EmpresaResponse response = new EmpresaResponse();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(5);
		when(empresaRepository.listarPorPagina(10, 1)).thenReturn(Map.of("total", 1));
		when(empresaRepository.listarPorPaginaENome(10, 1, "Acme")).thenReturn(Map.of("total", 2));
		when(empresaRepository.buscarPorId(20)).thenReturn(response);

		service.cadastrar(cadastrar);
		assertEquals(Map.of("total", 1), service.listarPorPagina(10, 1));
		assertEquals(Map.of("total", 2), service.listarPorPaginaENome(10, 1, "Acme"));
		assertEquals(response, service.buscarPorId(20));
		service.atualizar(atualizar);
		service.salvarInfraestrutura("Rede", 20);
		service.excluir(20);

		verify(empresaRepository).cadastrar(cadastrar, 5);
		verify(empresaRepository).atualizar(atualizar);
		verify(empresaRepository).salvarInfraEstrutura("Rede", 20);
		verify(empresaRepository).excluir(20);
		verify(notificacaoService).notificarAlteracao("EMPRESA", 20, "atualizou");
		verify(notificacaoService).notificarAlteracao("EMPRESA", 20, "atualizou a infraestrutura de");
	}

	@Test
	void deveCobrirFluxosBasicosDeEquipamento() {
		EquipamentoServiceImpl service = new EquipamentoServiceImpl(equipamentoRepository, currentUserService, notificacaoService);
		CadastrarEquipamentoRequest cadastrar = new CadastrarEquipamentoRequest();
		AtualizarEquipamentoRequest atualizar = new AtualizarEquipamentoRequest();
		atualizar.setId(30);
		EquipamentoResponse response = new EquipamentoResponse();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(8);
		when(equipamentoRepository.listarPorPagina(10, 1, 20)).thenReturn(Map.of("total", 1));
		when(equipamentoRepository.buscarPorId(30)).thenReturn(response);

		service.cadastrar(cadastrar);
		assertEquals(Map.of("total", 1), service.listarPorPagina(10, 1, 20));
		assertEquals(response, service.buscarPorId(30));
		service.atualizar(atualizar);
		service.excluir(30);

		verify(equipamentoRepository).cadastrar(cadastrar, 8);
		verify(equipamentoRepository).atualizar(atualizar);
		verify(equipamentoRepository).excluir(30);
		verify(notificacaoService).notificarAlteracao("EQUIPAMENTO", 30, "atualizou");
	}

	@Test
	void deveCobrirFluxosBasicosDeServico() {
		ServicoServiceImpl service = new ServicoServiceImpl(servicoRepository, currentUserService, notificacaoService);
		CadastrarServicoRequest cadastrar = new CadastrarServicoRequest();
		AtualizarServicoRequest atualizar = new AtualizarServicoRequest();
		atualizar.setCodigo(40);
		ServicoResponse response = new ServicoResponse();
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(11);
		when(servicoRepository.listarPorPagina(10, 1, "teste")).thenReturn(Map.of("total", 1));
		when(servicoRepository.listarAtivos()).thenReturn(List.of(response));
		when(servicoRepository.buscarPorCodigo(40)).thenReturn(response);

		service.cadastrar(cadastrar);
		assertEquals(Map.of("total", 1), service.listarPorPagina(10, 1, "teste"));
		assertEquals(List.of(response), service.listarAtivos());
		assertEquals(response, service.buscarPorCodigo(40));
		service.atualizar(atualizar);
		service.excluir(40);

		verify(servicoRepository).cadastrar(cadastrar, 11);
		verify(servicoRepository).atualizar(atualizar);
		verify(servicoRepository).excluir(40);
		verify(notificacaoService).notificarAlteracao("SERVICO", 40, "atualizou");
	}
}
