package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ManutencaoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;

@ExtendWith(MockitoExtension.class)
class ManutencaoServiceImplTest {

	@Mock
	private ManutencaoRepository repository;
	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private NotificacaoService notificacaoService;

	private ManutencaoServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new ManutencaoServiceImpl(repository, currentUserService, notificacaoService);
	}

	@Test
	void deveCadastrarComHistoricoDeAbertura() {
		CadastrarManutencaoRequest request = new CadastrarManutencaoRequest();
		request.setObservacoes("Trocar peca");
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(6);
		when(repository.cadastrar(request, 6)).thenReturn(91);

		assertEquals(91, service.cadastrar(request));
		assertTrue(request.getObservacoes().contains("Registro aberto"));
		assertTrue(request.getObservacoes().contains("Trocar peca"));
	}

	@Test
	void deveDelegarListagemBuscaEExclusao() {
		Map<String, Object> resultado = Map.of("total", 0);
		ManutencaoResponse response = ManutencaoResponse.builder().id(5).build();
		when(repository.listarPorPagina(10, 1, 2)).thenReturn(resultado);
		when(repository.buscarPorId(5)).thenReturn(response);

		assertEquals(resultado, service.listarPorPagina(10, 1, 2));
		assertEquals(response, service.buscarPorId(5));
		service.excluir(5);

		verify(repository).excluir(5);
	}

	@Test
	void deveAtualizarComJustificativaQuandoDataAlterou() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 8, 0);
		AtualizarManutencaoRequest request = new AtualizarManutencaoRequest();
		request.setId(13);
		request.setData_inicio(inicio.plusHours(1));
		request.setJustificativa_alteracao_data("Equipamento indisponivel");
		request.setObservacoes("Nova janela");
		when(repository.buscarPorId(13)).thenReturn(ManutencaoResponse.builder()
				.data_inicio(inicio)
				.observacoes("Historico")
				.build());

		service.atualizar(request);

		assertTrue(request.getObservacoes().contains("Historico"));
		assertTrue(request.getObservacoes().contains("Equipamento indisponivel"));
		verify(repository).atualizar(request);
		verify(notificacaoService).notificarAlteracao("MANUTENCAO", 13, "atualizou");
	}

	@Test
	void deveBloquearAtualizacaoDeDataSemJustificativa() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 8, 0);
		AtualizarManutencaoRequest request = new AtualizarManutencaoRequest();
		request.setId(13);
		request.setData_inicio(inicio.plusHours(1));
		when(repository.buscarPorId(13)).thenReturn(ManutencaoResponse.builder().data_inicio(inicio).build());

		assertThrows(DefaultErrorException.class, () -> service.atualizar(request));
		verify(repository, never()).atualizar(request);
	}

	@Test
	void deveAlterarStatusEValidarStatusInvalido() {
		when(repository.buscarPorId(14)).thenReturn(ManutencaoResponse.builder().observacoes("Aberto").build());

		service.alterarStatus(14, 4, "Cancelado");

		verify(repository).alterarStatus(org.mockito.ArgumentMatchers.eq(14), org.mockito.ArgumentMatchers.eq(4),
				org.mockito.ArgumentMatchers.eq("Cancelado"), contains("CANCELADO"));
		verify(notificacaoService).notificarAlteracao("MANUTENCAO", 14, "alterou o status de");
		assertThrows(DefaultErrorException.class, () -> service.alterarStatus(14, 9, null));
		verify(repository, never()).alterarStatus(org.mockito.ArgumentMatchers.eq(14), org.mockito.ArgumentMatchers.eq(9),
				org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.anyString());
	}
}
