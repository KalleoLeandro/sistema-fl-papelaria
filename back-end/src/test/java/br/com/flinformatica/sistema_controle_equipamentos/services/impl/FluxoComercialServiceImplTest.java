package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FluxoComercialRepository;

@ExtendWith(MockitoExtension.class)
class FluxoComercialServiceImplTest {

	@Mock
	private FluxoComercialRepository repository;

	private FluxoComercialServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new FluxoComercialServiceImpl(repository);
	}

	@Test
	void deveCriarNovoPdvMesmoQuandoExistirOutroEmAberto() {
		OrcamentoResponse orcamento = OrcamentoResponse.builder()
				.id(77)
				.origem_tipo("PDV")
				.status("ABERTO")
				.cliente_nome("Consumidor final")
				.total_geral(BigDecimal.ZERO)
				.build();
		when(repository.inserirOrcamento(org.mockito.ArgumentMatchers.isNull(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any())).thenReturn(77);
		when(repository.buscarOrcamentoPorId(77)).thenReturn(orcamento);

		OrcamentoResponse response = service.criarOrcamentoPdv(null);

		assertNotNull(response);
		assertEquals(77, response.getId());
		verify(repository, never()).buscarIdPdvAtivo();
		verify(repository).buscarOrcamentoPorId(77);
		verify(repository).inserirOrcamento(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any());
	}
}
