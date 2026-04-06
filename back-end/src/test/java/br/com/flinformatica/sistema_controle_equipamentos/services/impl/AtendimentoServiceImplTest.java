package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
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
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AtendimentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceImplTest {

	@Mock
	private AtendimentoRepository repository;
	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private NotificacaoService notificacaoService;

	private AtendimentoServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AtendimentoServiceImpl(repository, currentUserService, notificacaoService);
	}

	@Test
	void deveCadastrarComHistoricoDeAbertura() {
		CadastrarAtendimentoRequest request = new CadastrarAtendimentoRequest();
		request.setObservacoes("Primeira visita");
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(4);
		when(repository.cadastrarAtendimento(request, 4)).thenReturn(55);

		assertEquals(55, service.cadastrar(request));
		assertTrue(request.getObservacoes().contains("Registro aberto"));
		assertTrue(request.getObservacoes().contains("Primeira visita"));
	}

	@Test
	void deveDelegarListagemBuscaEExclusao() {
		Map<String, Object> resultado = Map.of("total", 0);
		AtendimentoResponse response = AtendimentoResponse.builder().id(9).build();
		when(repository.listarPorPagina(10, 2, 3)).thenReturn(resultado);
		when(repository.buscarPorId(9)).thenReturn(response);

		assertEquals(resultado, service.listarPorPagina(10, 2, 3));
		assertEquals(response, service.buscarPorId(9));
		service.excluir(9);

		verify(repository).excluir(9);
	}

	@Test
	void deveAtualizarComJustificativaQuandoDataAlterou() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 10, 0);
		AtualizarAtendimentoRequest request = new AtualizarAtendimentoRequest();
		request.setId(12);
		request.setData_inicio(inicio.plusHours(1));
		request.setData_fim(inicio.plusHours(3));
		request.setObservacoes("Reagendado");
		request.setJustificativa_alteracao_data("Cliente pediu");
		when(repository.buscarPorId(12)).thenReturn(AtendimentoResponse.builder()
				.id(12)
				.data_inicio(inicio)
				.data_fim(inicio.plusHours(2))
				.observacoes("Historico")
				.build());

		service.atualizar(request);

		assertTrue(request.getObservacoes().contains("Historico"));
		assertTrue(request.getObservacoes().contains("Cliente pediu"));
		verify(repository).atualizar(request);
		verify(notificacaoService).notificarAlteracao("ATENDIMENTO", 12, "atualizou");
	}

	@Test
	void deveBloquearAtualizacaoDeDataSemJustificativa() {
		LocalDateTime inicio = LocalDateTime.of(2026, 4, 6, 10, 0);
		AtualizarAtendimentoRequest request = new AtualizarAtendimentoRequest();
		request.setId(12);
		request.setData_inicio(inicio.plusHours(1));
		when(repository.buscarPorId(12)).thenReturn(AtendimentoResponse.builder().data_inicio(inicio).build());

		assertThrows(DefaultErrorException.class, () -> service.atualizar(request));
		verify(repository, never()).atualizar(request);
	}

	@Test
	void deveAlterarStatusEValidarStatusInvalido() {
		when(repository.buscarPorId(10)).thenReturn(AtendimentoResponse.builder().observacoes("Aberto").build());

		service.alterarStatus(10, 3, null);

		verify(repository).alterarStatus(org.mockito.ArgumentMatchers.eq(10), org.mockito.ArgumentMatchers.eq(3),
				org.mockito.ArgumentMatchers.isNull(), contains("FINALIZADO"));
		verify(notificacaoService).notificarAlteracao("ATENDIMENTO", 10, "alterou o status de");
		assertThrows(DefaultErrorException.class, () -> service.alterarStatus(10, 5, null));
		verify(repository, never()).alterarStatus(org.mockito.ArgumentMatchers.eq(10), org.mockito.ArgumentMatchers.eq(5),
				org.mockito.ArgumentMatchers.isNull(), anyString());
	}
}
