package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AtendimentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EquipamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ManutencaoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;

class CoreServiceImplsTest {

	private EmpresaRepository empresaRepository;
	private EquipamentoRepository equipamentoRepository;
	private AvulsoRepository avulsoRepository;
	private AtendimentoRepository atendimentoRepository;
	private ManutencaoRepository manutencaoRepository;
	private FluxoComercialService fluxoComercialService;

	private EmpresaServiceImpl empresaService;
	private EquipamentoServiceImpl equipamentoService;
	private AvulsoServiceImpl avulsoService;
	private AtendimentoServiceImpl atendimentoService;
	private ManutencaoServiceImpl manutencaoService;

	@BeforeEach
	void setUp() {
		empresaRepository = mock(EmpresaRepository.class);
		equipamentoRepository = mock(EquipamentoRepository.class);
		avulsoRepository = mock(AvulsoRepository.class);
		atendimentoRepository = mock(AtendimentoRepository.class);
		manutencaoRepository = mock(ManutencaoRepository.class);
		fluxoComercialService = mock(FluxoComercialService.class);

		empresaService = new EmpresaServiceImpl(empresaRepository);
		equipamentoService = new EquipamentoServiceImpl(equipamentoRepository);
		avulsoService = new AvulsoServiceImpl(avulsoRepository, fluxoComercialService);
		atendimentoService = new AtendimentoServiceImpl(atendimentoRepository, fluxoComercialService);
		manutencaoService = new ManutencaoServiceImpl(manutencaoRepository, fluxoComercialService);
	}

	@Test
	void deveDelegarOperacoesDeEmpresa() {
		CadastrarEmpresaRequest cadastro = new CadastrarEmpresaRequest();
		AtualizarEmpresaRequest atualizacao = new AtualizarEmpresaRequest();
		EmpresaResponse empresa = new EmpresaResponse();
		when(empresaRepository.listarPorPagina(10, 2)).thenReturn(Map.of("lista", List.of()));
		when(empresaRepository.listarPorPaginaENome(10, 2, "Acme")).thenReturn(Map.of("lista", List.of("Acme")));
		when(empresaRepository.buscarPorId(1)).thenReturn(empresa);

		empresaService.cadastrar(cadastro);
		assertEquals(empresa, empresaService.buscarPorId(1));
		assertEquals(1, empresaService.listarPorPagina(10, 2).size());
		assertEquals(1, empresaService.listarPorPaginaENome(10, 2, "Acme").size());
		empresaService.atualizar(atualizacao);
		empresaService.excluir(1);
		empresaService.salvarInfraestrutura("infra", 1);

		verify(empresaRepository).cadastrar(cadastro);
		verify(empresaRepository).atualizar(atualizacao);
		verify(empresaRepository).excluir(1);
		verify(empresaRepository).salvarInfraEstrutura("infra", 1);
	}

	@Test
	void deveDelegarOperacoesDeEquipamento() {
		CadastrarEquipamentoRequest cadastro = new CadastrarEquipamentoRequest();
		AtualizarEquipamentoRequest atualizacao = new AtualizarEquipamentoRequest();
		EquipamentoResponse response = new EquipamentoResponse();
		when(equipamentoRepository.listarPorPagina(10, 1, 3)).thenReturn(Map.of("lista", List.of()));
		when(equipamentoRepository.buscarPorId(9)).thenReturn(response);

		equipamentoService.cadastrar(cadastro);
		assertEquals(response, equipamentoService.buscarPorId(9));
		assertEquals(1, equipamentoService.listarPorPagina(10, 1, 3).size());
		equipamentoService.atualizar(atualizacao);
		equipamentoService.excluir(9);

		verify(equipamentoRepository).cadastrar(cadastro);
		verify(equipamentoRepository).atualizar(atualizacao);
		verify(equipamentoRepository).excluir(9);
	}

	@Test
	void deveDelegarOperacoesDeAvulsoEValidarStatus() {
		CadastrarAvulsoRequest cadastro = new CadastrarAvulsoRequest();
		AtualizarAvulsoRequest atualizacao = new AtualizarAvulsoRequest();
		AvulsoResponse response = new AvulsoResponse();
		atualizacao.setId(2);
		atualizacao.setData_inicio(java.time.LocalDateTime.of(2026, 3, 21, 9, 0));
		atualizacao.setData_fim(java.time.LocalDateTime.of(2026, 3, 21, 11, 0));
		response.setData_inicio(java.time.LocalDateTime.of(2026, 3, 21, 9, 0));
		response.setData_fim(java.time.LocalDateTime.of(2026, 3, 21, 11, 0));
		when(avulsoRepository.listarPorPagina(10, 1)).thenReturn(Map.of("lista", List.of()));
		when(avulsoRepository.listarPorAtributoEPagina(10, 1, "abc", "nome")).thenReturn(Map.of("lista", List.of("x")));
		when(avulsoRepository.cadastrar(cadastro)).thenReturn(2);
		when(avulsoRepository.buscarPorId(2)).thenReturn(response);

		avulsoService.cadastrar(cadastro);
		assertEquals(response, avulsoService.buscarPorId(2));
		assertEquals(1, avulsoService.listarPorPagina(10, 1).size());
		assertEquals(1, avulsoService.listarPorAtributoEPagina(10, 1, "abc", "nome").size());
		avulsoService.atualizar(atualizacao);
		avulsoService.alterarStatus(2, 4, "motivo");
		avulsoService.excluir(2);

		DefaultErrorException exception = assertThrows(DefaultErrorException.class,
				() -> avulsoService.alterarStatus(2, 5, "motivo"));
		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());

		verify(avulsoRepository).cadastrar(cadastro);
		verify(fluxoComercialService).gerarOrcamentoParaOrigem("AVULSO", 2);
		verify(avulsoRepository).atualizar(atualizacao);
		verify(avulsoRepository).alterarStatus(eq(2), eq(4), eq("motivo"), anyString());
		verify(avulsoRepository).excluir(2);
	}

	@Test
	void deveDelegarOperacoesDeAtendimentoEValidarStatus() {
		CadastrarAtendimentoRequest cadastro = new CadastrarAtendimentoRequest();
		AtualizarAtendimentoRequest atualizacao = new AtualizarAtendimentoRequest();
		AtendimentoResponse response = new AtendimentoResponse();
		atualizacao.setId(7);
		atualizacao.setData_inicio(java.time.LocalDateTime.of(2026, 3, 21, 14, 0));
		atualizacao.setData_fim(java.time.LocalDateTime.of(2026, 3, 21, 15, 0));
		response.setData_inicio(java.time.LocalDateTime.of(2026, 3, 21, 14, 0));
		response.setData_fim(java.time.LocalDateTime.of(2026, 3, 21, 15, 0));
		when(atendimentoRepository.cadastrarAtendimento(cadastro)).thenReturn(7);
		when(atendimentoRepository.listarPorPagina(10, 1, 7)).thenReturn(Map.of("lista", List.of()));
		when(atendimentoRepository.buscarPorId(7)).thenReturn(response);

		atendimentoService.cadastrar(cadastro);
		assertEquals(response, atendimentoService.buscarPorId(7));
		assertEquals(1, atendimentoService.listarPorPagina(10, 1, 7).size());
		atendimentoService.atualizar(atualizacao);
		atendimentoService.alterarStatus(7, 3, "motivo");
		atendimentoService.excluir(7);

		DefaultErrorException exception = assertThrows(DefaultErrorException.class,
				() -> atendimentoService.alterarStatus(7, 8, "motivo"));
		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());

		verify(atendimentoRepository).cadastrarAtendimento(cadastro);
		verify(fluxoComercialService).gerarOrcamentoParaOrigem("ATENDIMENTO", 7);
		verify(atendimentoRepository).atualizar(atualizacao);
		verify(atendimentoRepository).alterarStatus(eq(7), eq(3), eq("motivo"), anyString());
		verify(atendimentoRepository).excluir(7);
	}

	@Test
	void deveDelegarOperacoesDeManutencaoEValidarStatus() {
		CadastrarManutencaoRequest cadastro = new CadastrarManutencaoRequest();
		AtualizarManutencaoRequest atualizacao = new AtualizarManutencaoRequest();
		ManutencaoResponse response = new ManutencaoResponse();
		atualizacao.setId(6);
		atualizacao.setData_inicio(java.time.LocalDateTime.of(2026, 3, 21, 10, 0));
		atualizacao.setData_fim(java.time.LocalDateTime.of(2026, 3, 21, 12, 0));
		response.setData_inicio(java.time.LocalDateTime.of(2026, 3, 21, 10, 0));
		response.setData_fim(java.time.LocalDateTime.of(2026, 3, 21, 12, 0));
		when(manutencaoRepository.cadastrar(cadastro)).thenReturn(6);
		when(manutencaoRepository.listarPorPagina(10, 1, 6)).thenReturn(Map.of("lista", List.of()));
		when(manutencaoRepository.buscarPorId(6)).thenReturn(response);

		manutencaoService.cadastrar(cadastro);
		assertEquals(response, manutencaoService.buscarPorId(6));
		assertEquals(1, manutencaoService.listarPorPagina(10, 1, 6).size());
		manutencaoService.atualizar(atualizacao);
		manutencaoService.alterarStatus(6, 1, "motivo");
		manutencaoService.excluir(6);

		DefaultErrorException exception = assertThrows(DefaultErrorException.class,
				() -> manutencaoService.alterarStatus(6, 9, "motivo"));
		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());

		verify(manutencaoRepository).cadastrar(cadastro);
		verify(fluxoComercialService).gerarOrcamentoParaOrigem("MANUTENCAO", 6);
		verify(manutencaoRepository).atualizar(atualizacao);
		verify(manutencaoRepository).alterarStatus(eq(6), eq(1), eq("motivo"), anyString());
		verify(manutencaoRepository).excluir(6);
	}
}
