package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.result.UpdateResult;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.NotificacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.RegistroAutoriaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceImplTest {

	@Mock
	private MongoTemplate mongoTemplate;
	@Mock
	private CurrentUserService currentUserService;
	@Mock
	private RegistroAutoriaRepository registroAutoriaRepository;
	@Mock
	private LoginRepository loginRepository;
	@Mock
	private MongoCollection<Document> collection;

	private NotificacaoServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new NotificacaoServiceImpl(mongoTemplate, currentUserService, registroAutoriaRepository, loginRepository);
	}

	@Test
	void deveNotificarAlteracaoParaUsuarioCriadorDiferente() {
		when(currentUserService.buscarUsuarioAtual()).thenReturn(ExecutorResponse.builder().id(1).nome("Ana").build());
		when(registroAutoriaRepository.buscarIdUsuarioCriacao("VENDA", 44)).thenReturn(2);
		when(loginRepository.buscarExecutorPorId(2)).thenReturn(ExecutorResponse.builder().id(2).nome("Bruno").build());
		when(mongoTemplate.getCollection("notificacoes")).thenReturn(collection);

		service.notificarAlteracao("VENDA", 44, " atualizou ");

		ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
		verify(collection).insertOne(captor.capture());
		assertEquals(2, captor.getValue().getInteger("usuarioDestinoId"));
		assertEquals("VENDA", captor.getValue().getString("tipoRegistro"));
		assertEquals("Venda atualizou", captor.getValue().getString("titulo"));
		assertFalse(captor.getValue().getBoolean("lida"));
	}

	@Test
	void deveIgnorarNotificacaoParaMesmoUsuarioOuSemAutor() {
		when(currentUserService.buscarUsuarioAtual()).thenReturn(ExecutorResponse.builder().id(1).nome("Ana").build());
		when(registroAutoriaRepository.buscarIdUsuarioCriacao("VENDA", 44)).thenReturn(1);
		service.notificarAlteracao("VENDA", 44, null);

		when(registroAutoriaRepository.buscarIdUsuarioCriacao("VENDA", 45)).thenReturn(null);
		service.notificarAlteracao("VENDA", 45, null);

		verify(mongoTemplate, never()).getCollection("notificacoes");
	}

	@Test
	void deveListarEContarMinhasNotificacoes() {
		ObjectId id = new ObjectId();
		Document document = new Document("_id", id)
				.append("titulo", "Titulo")
				.append("mensagem", "Mensagem")
				.append("tipoRegistro", "AVULSO")
				.append("registroId", 99L)
				.append("usuarioOrigemId", 1)
				.append("usuarioOrigemNome", "Ana")
				.append("lida", false)
				.append("criadoEm", Date.from(LocalDateTime.of(2026, 4, 6, 10, 0)
						.atZone(java.time.ZoneId.systemDefault()).toInstant()))
				.append("lidaEm", "2026-04-06T11:00:00");
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(2);
		when(mongoTemplate.find(any(Query.class), eq(Document.class), eq("notificacoes"))).thenReturn(List.of(document));
		when(mongoTemplate.count(any(Query.class), eq("notificacoes"))).thenReturn(7L);

		List<NotificacaoResponse> notificacoes = service.listarMinhas(0);

		assertEquals(id.toHexString(), notificacoes.get(0).getId());
		assertEquals(99L, notificacoes.get(0).getRegistro_id());
		assertFalse(notificacoes.get(0).isLida());
		assertEquals(7L, service.contarNaoLidas());
	}

	@Test
	void deveMarcarComoLidaEAtualizarHistorico() {
		ObjectId id = new ObjectId();
		Document notificacao = new Document("_id", id)
				.append("tipoRegistro", "VENDA")
				.append("registroId", 12L);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(2);
		when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq("notificacoes")))
				.thenReturn(UpdateResult.acknowledged(1, 1L, null));
		when(mongoTemplate.findOne(any(Query.class), eq(Document.class), eq("notificacoes"))).thenReturn(notificacao);

		service.marcarComoLida(id.toHexString());

		verify(mongoTemplate).findAndModify(any(Query.class), any(Update.class), eq(Document.class), eq("historico_eventos"));
	}

	@Test
	void deveValidarMarcacaoComoLida() {
		assertThrows(DefaultErrorException.class, () -> service.marcarComoLida("invalido"));

		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(2);
		when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq("notificacoes")))
				.thenReturn(UpdateResult.acknowledged(0, 0L, null));
		assertThrows(DefaultErrorException.class, () -> service.marcarComoLida(new ObjectId().toHexString()));
	}

	@Test
	void deveMarcarTodasComoLidasELimparAntigas() {
		Document notificacao = new Document("tipoRegistro", "ORCAMENTO").append("registroId", 5L);
		when(currentUserService.buscarIdUsuarioAtual()).thenReturn(2);
		when(mongoTemplate.find(any(Query.class), eq(Document.class), eq("notificacoes"))).thenReturn(List.of(notificacao));

		service.marcarTodasComoLidas();
		service.limparNotificacoesAntigas();

		verify(mongoTemplate).updateMulti(any(Query.class), any(Update.class), eq("notificacoes"));
		verify(mongoTemplate).findAndModify(any(Query.class), any(Update.class), eq(Document.class), eq("historico_eventos"));
		verify(mongoTemplate).remove(any(Query.class), eq("notificacoes"));
	}
}
