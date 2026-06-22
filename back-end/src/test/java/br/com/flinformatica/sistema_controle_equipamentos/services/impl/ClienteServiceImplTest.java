package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ClienteRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplTest {

	@Mock
	private ClienteRepository repository;

	@Mock
	private EmpresaRepository empresaRepository;

	private ClienteServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new ClienteServiceImpl(repository, empresaRepository);
	}

	@Test
	void deveBuscarDocumentoNormalizado() {
		ClienteResponse esperado = ClienteResponse.builder().nome("Ana").documento("123.456.789-09").build();
		when(repository.buscarPorDocumentoNormalizado("12345678909")).thenReturn(esperado);

		assertEquals(esperado, service.buscarPorDocumento("123.456.789-09"));
		verify(repository).buscarPorDocumentoNormalizado("12345678909");
	}

	@Test
	void deveIgnorarDocumentoEmBranco() {
		assertNull(service.buscarPorDocumento("   "));
		verify(repository, never()).buscarPorDocumentoNormalizado(any());
	}

	@Test
	void devePriorizarBuscaPorDocumentoQuandoTermoTemDigitos() {
		ClienteResponse cliente = ClienteResponse.builder().nome("Cliente").documento("11").build();
		when(repository.buscarPorDocumentoNormalizado("11")).thenReturn(cliente);
		when(empresaRepository.buscarClienteParceiroPorDocumentoNormalizado("11")).thenReturn(null);

		List<ClienteResponse> resposta = service.buscarPorNomeOuDocumento("  11  ");

		assertEquals(List.of(cliente), resposta);
		verify(repository, never()).buscarPorNome(any());
	}

	@Test
	void deveBuscarPorNomeQuandoNaoEncontrarDocumento() {
		ClienteResponse cliente = ClienteResponse.builder().nome("Maria").build();
		when(repository.buscarPorDocumentoNormalizado("123")).thenReturn(null);
		when(empresaRepository.buscarClienteParceiroPorDocumentoNormalizado("123")).thenReturn(null);
		when(repository.buscarPorNome("Maria 123")).thenReturn(List.of(cliente));
		when(empresaRepository.buscarClientesParceirosPorNome("Maria 123")).thenReturn(List.of());

		assertEquals(List.of(cliente), service.buscarPorNomeOuDocumento(" Maria 123 "));
		verify(repository).buscarPorNome("Maria 123");
	}

	@Test
	void deveBuscarEmpresaParceiraQuandoNaoEncontrarClientePorDocumento() {
		ClienteResponse empresa = ClienteResponse.builder().nome("Empresa Parceira").documento("12.345.678/0001-90").build();
		when(repository.buscarPorDocumentoNormalizado("12345678000190")).thenReturn(null);
		when(empresaRepository.buscarClienteParceiroPorDocumentoNormalizado("12345678000190")).thenReturn(empresa);

		assertEquals(empresa, service.buscarPorDocumento("12.345.678/0001-90"));
		verify(empresaRepository).buscarClienteParceiroPorDocumentoNormalizado("12345678000190");
	}

	@Test
	void deveCombinarClientesEEmpresasNaBuscaPorNome() {
		ClienteResponse cliente = ClienteResponse.builder().nome("Maria Cliente").build();
		ClienteResponse empresa = ClienteResponse.builder().nome("Maria Empresa").build();
		when(repository.buscarPorNome("Maria")).thenReturn(List.of(cliente));
		when(empresaRepository.buscarClientesParceirosPorNome("Maria")).thenReturn(List.of(empresa));

		assertEquals(List.of(cliente, empresa), service.buscarPorNomeOuDocumento("Maria"));
		verify(repository).buscarPorNome("Maria");
		verify(empresaRepository).buscarClientesParceirosPorNome("Maria");
	}

	@Test
	void deveRetornarListaVaziaParaBuscaSemTermo() {
		assertTrue(service.buscarPorNomeOuDocumento(" ").isEmpty());
		verify(repository, never()).buscarPorNome(any());
		verify(repository, never()).buscarPorDocumentoNormalizado(any());
	}

	@Test
	void deveSalvarClienteNormalizadoComDocumentoOpcional() {
		ClienteResponse request = ClienteResponse.builder()
				.nome("  Joao Silva  ")
				.documento(" 123.456.789-09 ")
				.endereco(" Rua A ")
				.complemento(" ")
				.email(" joao@teste.com ")
				.build();

		service.salvarOuAtualizar(request);

		ArgumentCaptor<ClienteResponse> captor = ArgumentCaptor.forClass(ClienteResponse.class);
		verify(repository).salvarOuAtualizar(captor.capture(), eq("12345678909"));
		assertEquals("Joao Silva", captor.getValue().getNome());
		assertEquals("123.456.789-09", captor.getValue().getDocumento());
		assertEquals("Rua A", captor.getValue().getEndereco());
		assertNull(captor.getValue().getComplemento());
		assertEquals("joao@teste.com", captor.getValue().getEmail());
	}

	@Test
	void deveIgnorarClienteSemNome() {
		service.salvarOuAtualizar(ClienteResponse.builder().documento("123").build());

		verify(repository, never()).salvarOuAtualizar(any(), any());
	}
}
