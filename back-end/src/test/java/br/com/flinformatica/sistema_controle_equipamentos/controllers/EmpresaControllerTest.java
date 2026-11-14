package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.EmpresaService;

class EmpresaControllerTest {

	private EmpresaService empresaService;
	private EmpresaController controller;

	@BeforeEach
	void setUp() {
		empresaService = mock(EmpresaService.class);
		controller = new EmpresaController(empresaService);
	}

	@Test
	void deveDelegarFluxosDeEmpresaAoServico() {
		CadastrarEmpresaRequest cadastro = new CadastrarEmpresaRequest();
		AtualizarEmpresaRequest atualizacao = new AtualizarEmpresaRequest();
		EmpresaResponse empresa = new EmpresaResponse();

		when(empresaService.listarPorPagina(10, 1)).thenReturn(Map.of("data", java.util.List.of()));
		when(empresaService.listarPorPaginaENome(10, 1, "Acme")).thenReturn(Map.of("data", java.util.List.of("Acme")));
		when(empresaService.buscarPorId(2)).thenReturn(empresa);

		assertEquals(HttpStatus.CREATED, controller.cadastrar(cadastro).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorPagina(10, 1).getStatusCode());
		assertEquals(HttpStatus.OK, controller.listarTodasPorPaginaENome(10, 1, "Acme").getStatusCode());
		assertEquals(empresa, controller.buscarPorId(2).getBody());
		assertEquals(HttpStatus.NO_CONTENT, controller.atualizar(atualizacao).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.excluirPorId(2).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.salvarInfra("infra", 2).getStatusCode());

		verify(empresaService).cadastrar(cadastro);
		verify(empresaService).atualizar(atualizacao);
		verify(empresaService).excluir(2);
		verify(empresaService).salvarInfraestrutura("infra", 2);
	}
}
