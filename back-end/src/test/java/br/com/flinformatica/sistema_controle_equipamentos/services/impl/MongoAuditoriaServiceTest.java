package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.UpdateOptions;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OutboxEventoDTO;

@ExtendWith(MockitoExtension.class)
class MongoAuditoriaServiceTest {

	@Mock
	private MongoTemplate mongoTemplate;
	@Mock
	private MongoCollection<Document> historicoCollection;
	@Mock
	private MongoCollection<Document> dashboardCollection;

	private MongoAuditoriaService service;

	@BeforeEach
	void setUp() {
		service = new MongoAuditoriaService(mongoTemplate);
	}

	@Test
	void deveRegistrarHistoricoEDashboardComUsuarioDoPayload() throws Exception {
		when(mongoTemplate.getCollection("historico_eventos")).thenReturn(historicoCollection);
		when(mongoTemplate.getCollection("dashboard_resumo")).thenReturn(dashboardCollection);
		OutboxEventoDTO evento = OutboxEventoDTO.builder()
				.aggregateType("VENDA")
				.aggregateId(77)
				.eventType("VENDA_GERADA")
				.payload(new ObjectMapper().readTree("{\"usuarioChave\":\"ana\"}"))
				.build();

		service.processar(evento);

		ArgumentCaptor<Document> historicoCaptor = ArgumentCaptor.forClass(Document.class);
		verify(historicoCollection).insertOne(historicoCaptor.capture());
		assertEquals("ana", historicoCaptor.getValue().getString("usuarioChave"));
		assertEquals("VENDA", historicoCaptor.getValue().getString("tipoRegistroAlterado"));
		verify(dashboardCollection).updateOne(any(Document.class), any(Document.class), any(UpdateOptions.class));
	}

	@Test
	void deveUsarLoginOuSistemaQuandoPayloadNaoTemUsuarioChave() throws Exception {
		when(mongoTemplate.getCollection("historico_eventos")).thenReturn(historicoCollection);
		when(mongoTemplate.getCollection("dashboard_resumo")).thenReturn(dashboardCollection);
		service.processar(OutboxEventoDTO.builder()
				.aggregateType("ORCAMENTO")
				.aggregateId(1)
				.eventType("ORCAMENTO_GERADO")
				.payload(new ObjectMapper().readTree("{\"login\":\"bruno\"}"))
				.build());
		service.processar(OutboxEventoDTO.builder()
				.aggregateType("ORCAMENTO")
				.aggregateId(2)
				.eventType("ORCAMENTO_GERADO")
				.build());

		ArgumentCaptor<Document> historicoCaptor = ArgumentCaptor.forClass(Document.class);
		verify(historicoCollection, org.mockito.Mockito.times(2)).insertOne(historicoCaptor.capture());
		assertEquals("bruno", historicoCaptor.getAllValues().get(0).getString("usuarioChave"));
		assertEquals("sistema", historicoCaptor.getAllValues().get(1).getString("usuarioChave"));
	}
}
