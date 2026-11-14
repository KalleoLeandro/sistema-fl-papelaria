package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.mongodb.client.result.UpdateResult;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.NotificacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.RegistroAutoriaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificacaoServiceImpl implements NotificacaoService {

	private static final int LIMITE_PADRAO = 20;

	private final MongoTemplate mongoTemplate;
	private final CurrentUserService currentUserService;
	private final RegistroAutoriaRepository registroAutoriaRepository;
	private final LoginRepository loginRepository;

	@Override
	public void notificarAlteracao(String tipoRegistro, long registroId, String acao) {
		ExecutorResponse usuarioOrigem = currentUserService.buscarUsuarioAtual();
		Integer usuarioDestinoId = registroAutoriaRepository.buscarIdUsuarioCriacao(tipoRegistro, registroId);
		if (usuarioDestinoId == null || usuarioDestinoId.equals(usuarioOrigem.getId())) {
			return;
		}

		ExecutorResponse usuarioDestino = loginRepository.buscarExecutorPorId(usuarioDestinoId);
		LocalDateTime agora = LocalDateTime.now();
		String tipoLegivel = tipoRegistroLegivel(tipoRegistro);
		String acaoNormalizada = acao == null || acao.isBlank() ? "atualizado" : acao.trim();

		Document notificacao = new Document()
				.append("usuarioDestinoId", usuarioDestinoId)
				.append("usuarioDestinoNome", usuarioDestino.getNome())
				.append("usuarioOrigemId", usuarioOrigem.getId())
				.append("usuarioOrigemNome", usuarioOrigem.getNome())
				.append("tipoRegistro", tipoRegistro.toUpperCase())
				.append("registroId", registroId)
				.append("titulo", tipoLegivel + " " + acaoNormalizada)
				.append("mensagem", usuarioOrigem.getNome() + " " + acaoNormalizada + " " + tipoLegivel.toLowerCase()
						+ " #" + registroId + ".")
				.append("lida", false)
				.append("criadoEm", agora)
				.append("lidaEm", null);
		mongoTemplate.getCollection("notificacoes").insertOne(notificacao);
	}

	@Override
	public List<NotificacaoResponse> listarMinhas(int limite) {
		int limiteNormalizado = limite <= 0 ? LIMITE_PADRAO : Math.min(limite, 100);
		Integer usuarioAtualId = currentUserService.buscarIdUsuarioAtual();
		Query query = new Query()
				.addCriteria(Criteria.where("usuarioDestinoId").is(usuarioAtualId))
				.with(Sort.by(Sort.Direction.DESC, "criadoEm"))
				.limit(limiteNormalizado);

		List<Document> documentos = mongoTemplate.find(query, Document.class, "notificacoes");
		List<NotificacaoResponse> notificacoes = new ArrayList<>();
		for (Document documento : documentos) {
			notificacoes.add(mapear(documento));
		}
		return notificacoes;
	}

	@Override
	public long contarNaoLidas() {
		Integer usuarioAtualId = currentUserService.buscarIdUsuarioAtual();
		Query query = new Query().addCriteria(Criteria.where("usuarioDestinoId").is(usuarioAtualId)
				.and("lida").is(false));
		return mongoTemplate.count(query, "notificacoes");
	}

	@Override
	public void marcarComoLida(String id) {
		ObjectId objectId = parseObjectId(id);
		Integer usuarioAtualId = currentUserService.buscarIdUsuarioAtual();
		Query query = new Query().addCriteria(Criteria.where("_id").is(objectId)
				.and("usuarioDestinoId").is(usuarioAtualId));
		LocalDateTime agora = LocalDateTime.now();
		Update update = new Update()
				.set("lida", true)
				.set("lidaEm", agora);
		UpdateResult resultado = mongoTemplate.updateFirst(query, update, "notificacoes");
		if (resultado.getMatchedCount() == 0) {
			throw new DefaultErrorException("Notificacao nao encontrada.", HttpStatus.NOT_FOUND);
		}

		Document notificacao = mongoTemplate.findOne(query, Document.class, "notificacoes");
		if (notificacao != null) {
			atualizarHistoricoComoLido(notificacao, agora);
		}
	}

	@Override
	public void marcarTodasComoLidas() {
		Integer usuarioAtualId = currentUserService.buscarIdUsuarioAtual();
		Query query = new Query().addCriteria(Criteria.where("usuarioDestinoId").is(usuarioAtualId)
				.and("lida").is(false));
		List<Document> notificacoes = mongoTemplate.find(query, Document.class, "notificacoes");
		LocalDateTime agora = LocalDateTime.now();
		Update update = new Update()
				.set("lida", true)
				.set("lidaEm", agora);
		mongoTemplate.updateMulti(query, update, "notificacoes");
		notificacoes.forEach((notificacao) -> atualizarHistoricoComoLido(notificacao, agora));
	}

	@Scheduled(cron = "0 0 6 * * *", zone = "America/Sao_Paulo")
	public void limparNotificacoesAntigas() {
		LocalDateTime limite = LocalDateTime.now().minusDays(3);
		Date limiteDate = Date.from(limite.atZone(ZoneId.of("America/Sao_Paulo")).toInstant());
		Query query = new Query().addCriteria(Criteria.where("criadoEm").lt(limiteDate));
		mongoTemplate.remove(query, "notificacoes");
	}

	private NotificacaoResponse mapear(Document documento) {
		Object id = documento.get("_id");
		Object registroId = documento.get("registroId");
		return NotificacaoResponse.builder()
				.id(id instanceof ObjectId objectId ? objectId.toHexString() : String.valueOf(id))
				.titulo(documento.getString("titulo"))
				.mensagem(documento.getString("mensagem"))
				.tipo_registro(documento.getString("tipoRegistro"))
				.registro_id(registroId instanceof Number number ? number.longValue() : null)
				.usuario_origem_id(documento.getInteger("usuarioOrigemId"))
				.usuario_origem_nome(documento.getString("usuarioOrigemNome"))
				.lida(Boolean.TRUE.equals(documento.getBoolean("lida")))
				.criado_em(toLocalDateTime(documento.get("criadoEm")))
				.lida_em(toLocalDateTime(documento.get("lidaEm")))
				.build();
	}

	private ObjectId parseObjectId(String id) {
		try {
			return new ObjectId(id);
		} catch (IllegalArgumentException exception) {
			throw new DefaultErrorException("Identificador de notificacao invalido.", HttpStatus.BAD_REQUEST);
		}
	}

	private String tipoRegistroLegivel(String tipoRegistro) {
		return switch (tipoRegistro == null ? "" : tipoRegistro.trim().toUpperCase()) {
		case "EMPRESA" -> "Empresa";
		case "EQUIPAMENTO" -> "Equipamento";
		case "MANUTENCAO" -> "Manutencao";
		case "ATENDIMENTO" -> "Atendimento";
		case "AVULSO" -> "Ordem de servico";
		case "AGENDAMENTO" -> "Agendamento";
		case "PRODUTO" -> "Produto";
		case "SERVICO" -> "Servico";
		case "ORCAMENTO" -> "Orcamento";
		case "VENDA" -> "Venda";
		default -> "Registro";
		};
	}

	private LocalDateTime toLocalDateTime(Object value) {
		if (value instanceof LocalDateTime localDateTime) {
			return localDateTime;
		}
		if (value instanceof Date date) {
			return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
		}
		if (value instanceof String stringValue && !stringValue.isBlank()) {
			try {
				return LocalDateTime.parse(stringValue);
			} catch (Exception exception) {
				return null;
			}
		}
		return null;
	}

	private void atualizarHistoricoComoLido(Document notificacao, LocalDateTime lidoEm) {
		String tipoRegistro = notificacao.getString("tipoRegistro");
		Object registroId = notificacao.get("registroId");
		if (tipoRegistro == null || !(registroId instanceof Number numeroRegistro)) {
			return;
		}

		Query historicoQuery = new Query().addCriteria(Criteria.where("tipoRegistroAlterado").is(tipoRegistro)
				.and("referenciaId").is(numeroRegistro.longValue())
				.and("lido").is(false))
				.with(Sort.by(Sort.Direction.DESC, "dataHora"))
				.limit(1);
		Update historicoUpdate = new Update()
				.set("lido", true)
				.set("lidoEm", lidoEm);
		mongoTemplate.findAndModify(historicoQuery, historicoUpdate, Document.class, "historico_eventos");
	}
}
