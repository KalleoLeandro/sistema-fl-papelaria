package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.time.LocalDateTime;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import com.mongodb.client.model.UpdateOptions;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OutboxEventoDTO;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MongoAuditoriaService {

	private final MongoTemplate mongoTemplate;

	public void processar(OutboxEventoDTO evento) {
		LocalDateTime agora = LocalDateTime.now();
		Document payload = evento.getPayload() == null
				? new Document()
				: Document.parse(evento.getPayload().toString());

		Document historico = new Document()
				.append("usuarioChave", resolveUsuarioChave(payload))
				.append("tipoRegistroAlterado", evento.getAggregateType())
				.append("referenciaId", evento.getAggregateId())
				.append("tipoEvento", evento.getEventType())
				.append("lido", false)
				.append("lidoEm", null)
				.append("dataHora", agora);
		mongoTemplate.getCollection("historico_eventos").insertOne(historico);

		Document filtroDashboard = new Document("_id", evento.getEventType());
		Document atualizacaoDashboard = new Document("$inc", new Document("quantidade", 1))
				.append("$set", new Document("aggregateType", evento.getAggregateType())
						.append("ultimaAtualizacao", agora)
						.append("ultimoAggregateId", evento.getAggregateId()));
		mongoTemplate.getCollection("dashboard_resumo").updateOne(filtroDashboard, atualizacaoDashboard,
				new UpdateOptions().upsert(true));
	}

	private String resolveUsuarioChave(Document payload) {
		Object usuarioChave = payload.get("usuarioChave");
		if (usuarioChave instanceof String usuario && !usuario.isBlank()) {
			return usuario;
		}

		Object login = payload.get("login");
		if (login instanceof String usuarioLogin && !usuarioLogin.isBlank()) {
			return usuarioLogin;
		}

		return "sistema";
	}
}
