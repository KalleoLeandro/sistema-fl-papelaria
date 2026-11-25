package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AgendamentoRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GoogleCalendarSync {
    public static final String FUSO_PADRAO = "America/Sao_Paulo";
    private static final Logger log = LoggerFactory.getLogger(GoogleCalendarSync.class);

    private final GoogleCalendarClient google;
    private final JdbcTemplate jdbc;
    private final AgendamentoRepository repository;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;

    private final ReentrantLock sincronizacao = new ReentrantLock();
    private String cursor;
    private Instant proximaConsulta = Instant.EPOCH;
    private volatile String fonte = "LOCAL";
    private volatile boolean requerAutorizacao;

    public void pendente(String evento, boolean excluir) {
        jdbc.update("""
                INSERT INTO agenda_google_pendencias(google_event_id, versao, excluir) VALUES (?, UUID(), ?)
                ON DUPLICATE KEY UPDATE versao = UUID(), excluir = ?, tentar_em = CURRENT_TIMESTAMP(6), tentativas = 0
                """, evento, excluir, excluir);
    }

    public Map<String, Object> status() {
        List<String> ultima = jdbc.query("""
                SELECT DATE_FORMAT(sincronizado_em, '%Y-%m-%dT%H:%i:%sZ') FROM agenda_google_conexao
                WHERE id = 1 AND sincronizado_em IS NOT NULL
                """, (rs, row) -> rs.getString(1));
        return Map.of("configurado", google.configured(), "conectado", google.connected(),
                "fonte", fonte, "requer_autorizacao", requerAutorizacao, "ultima_sincronizacao", ultima.isEmpty() ? "" : ultima.getFirst(),
                "pendencias", jdbc.queryForObject("SELECT COUNT(*) FROM agenda_google_pendencias", Long.class));
    }

    public void conectar(String code, String verifier) {
        sincronizacao.lock();
        try {
            google.connect(code, verifier);
            requerAutorizacao = false;
            cursor = null;
            proximaConsulta = Instant.EPOCH;
            jdbc.update("UPDATE agenda_google_pendencias SET tentar_em = CURRENT_TIMESTAMP(6), tentativas = 0");
        } finally {
            sincronizacao.unlock();
        }
    }

    @Scheduled(fixedDelay = 15000)
    public void sincronizar() {
        if (!sincronizacao.tryLock()) {
            return;
        }
        try {
            if (google.connected()) {
                enviarPendencias();
            }
            consultar();
        } catch (RuntimeException e) {
            log.warn("Google Calendar: envio interrompido ({})", erro(e));
        } finally {
            sincronizacao.unlock();
        }
    }

    public void consultar() {
        if (!sincronizacao.tryLock()) {
            return;
        }
        try {
            if (Instant.now().isBefore(proximaConsulta)) {
                return;
            }
            if (!google.connected()) {
                fonte = "LOCAL";
                return;
            }
            try {
                try {
                    importar(cursor);
                } catch (RestClientResponseException e) {
                    if (cursor == null || e.getStatusCode().value() != 410) {
                        throw e;
                    }
                    cursor = null;
                    importar(null);
                }
                requerAutorizacao = false;
                fonte = "GOOGLE";
                proximaConsulta = Instant.now().plusSeconds(10);
            } catch (RuntimeException e) {
                requerAutorizacao |= falhaDeAutorizacao(e);
                fonte = "LOCAL";
                proximaConsulta = Instant.now().plusSeconds(15);
                log.warn("Google Calendar: consulta indisponivel ({})", erro(e));
            }
        } finally {
            sincronizacao.unlock();
        }
    }

    private void enviarPendencias() {
        List<Pendencia> pendencias = jdbc.query("""
                SELECT google_event_id, versao, excluir, tentativas FROM agenda_google_pendencias
                WHERE tentar_em <= CURRENT_TIMESTAMP(6) ORDER BY tentar_em LIMIT 5
                """, (rs, row) -> new Pendencia(rs.getString(1), rs.getString(2), rs.getBoolean(3), rs.getInt(4)));
        for (Pendencia pendencia : pendencias) {
            try {
                if (pendencia.excluir()) {
                    google.delete(pendencia.evento());
                } else {
                    AgendamentoResponse agendamento = eventoDaOs(pendencia.evento())
                            ? buscarEventoDaOs(pendencia.evento()) : repository.buscarPorEventoGoogle(pendencia.evento());
                    if (agendamento == null) {
                        continue;
                    }
                    google.upsert(pendencia.evento(), evento(agendamento));
                }
                jdbc.update("DELETE FROM agenda_google_pendencias WHERE google_event_id = ? AND versao = ?",
                        pendencia.evento(), pendencia.versao());
            } catch (RuntimeException e) {
                int segundos = 15 << Math.min(pendencia.tentativas(), 7);
                jdbc.update("""
                        UPDATE agenda_google_pendencias
                        SET tentativas = tentativas + 1, tentar_em = TIMESTAMPADD(SECOND, ?, CURRENT_TIMESTAMP(6))
                        WHERE google_event_id = ? AND versao = ?
                        """, segundos, pendencia.evento(), pendencia.versao());
                log.warn("Google Calendar: alteracao pendente ({})", erro(e));
                if (!(e instanceof RestClientResponseException resposta)
                        || Set.of(401, 403, 429).contains(resposta.getStatusCode().value())
                        || resposta.getStatusCode().is5xxServerError()) {
                    break;
                }
            }
        }
    }

    private boolean falhaDeAutorizacao(RuntimeException e) {
        if (e instanceof AccessDeniedException) {
            return true;
        }
        if (e instanceof RestClientResponseException resposta) {
            int status = resposta.getStatusCode().value();
            if (status == 401) {
                return true;
            }
            if (status == 400 || status == 403) {
                try {
                    JsonNode erro = json.readTree(resposta.getResponseBodyAsByteArray()).path("error");
                    if (status == 400) {
                        return Set.of("invalid_grant", "invalid_client", "unauthorized_client").contains(erro.asText());
                    }
                    for (JsonNode detalhe : erro.path("errors")) {
                        if (Set.of("forbidden", "insufficientPermissions", "insufficientAuthenticationScopes")
                                .contains(detalhe.path("reason").asText())) {
                            return true;
                        }
                    }
                } catch (java.io.IOException ignored) {
                    return false;
                }
            }
        }
        return false;
    }

    private String erro(RuntimeException e) {
        return e instanceof RestClientResponseException response
                ? "HTTP " + response.getStatusCode().value() : e.getClass().getSimpleName();
    }

    private boolean eventoDaOs(String id) {
        return id.startsWith("sceos");
    }

    private AgendamentoResponse buscarEventoDaOs(String evento) {
        return jdbc.query("""
                SELECT google_event_id, id, titulo, data_inicio,
                       CASE WHEN status_atendimento IN (3,6) THEN COALESCE(data_fim, tma_finalizado_em, prazo_previsto)
                            ELSE prazo_previsto END AS fim_evento,
                       status_atendimento IN (3,6) AS finalizada
                FROM ordens_servico WHERE google_event_id = ? AND status_atendimento <> 4
                  AND prazo_previsto > data_inicio
                """, (rs, linha) -> {
                    String titulo = rs.getString("titulo");
                    String nome = (rs.getBoolean("finalizada") ? "\u2713 " : "") + "OS #" + rs.getInt("id");
                    if (titulo != null && !titulo.isBlank()) {
                        nome += " - " + titulo;
                    }
                    LocalDateTime inicio = rs.getObject("data_inicio", LocalDateTime.class);
                    LocalDateTime fim = rs.getObject("fim_evento", LocalDateTime.class);
                    return AgendamentoResponse.builder()
                            .google_event_id(rs.getString("google_event_id"))
                            .titulo(nome)
                            .data_agendamento(inicio)
                            // O fim do evento de dia inteiro no Google e exclusivo.
                            .data_fim((fim.isBefore(inicio) ? inicio : fim).toLocalDate().plusDays(1).atStartOfDay())
                            .fuso_horario(FUSO_PADRAO)
                            .dia_inteiro(true)
                            .build();
                }, evento).stream().findFirst().orElse(null);
    }

    private ObjectNode evento(AgendamentoResponse a) {
        ObjectNode evento = json.createObjectNode();
        evento.put("id", a.getGoogle_event_id());
        evento.put("summary", a.getTitulo());
        evento.put("description", a.getDetalhes() == null ? "" : a.getDetalhes());
        evento.put("location", a.getLocal_evento() == null ? "" : a.getLocal_evento());
        String cor = a.getCor_google();
        if ("".equals(cor)) {
            evento.putNull("colorId");
        } else if (cor != null) {
            evento.put("colorId", cor);
        }
        horario(evento.putObject("start"), a.getData_agendamento(), a);
        horario(evento.putObject("end"), a.getData_fim(), a);
        return evento;
    }

    private void horario(ObjectNode target, LocalDateTime data, AgendamentoResponse a) {
        if (Boolean.TRUE.equals(a.getDia_inteiro())) {
            target.put("date", data.toLocalDate().toString());
            target.putNull("dateTime");
            target.putNull("timeZone");
        } else {
            target.putNull("date");
            var zoned = data.atZone(ZoneId.of(a.getFuso_horario()));
            target.put("dateTime", zoned.toOffsetDateTime().format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            target.put("timeZone", a.getFuso_horario());
        }
    }

    private void importar(String token) {
        List<JsonNode> eventos = new ArrayList<>();
        String page = null;
        String nextCursor;
        String fusoCalendario;
        do {
            JsonNode response = google.list(page, token);
            if (response == null || !response.isObject()) {
                throw new IllegalStateException("Invalid Google Calendar response");
            }
            if (!List.of("owner", "writer").contains(response.path("accessRole").asText())) {
                throw new AccessDeniedException("Google Calendar requires write access");
            }
            response.path("items").forEach(eventos::add);
            fusoCalendario = response.path("timeZone").asText(FUSO_PADRAO);
            page = response.path("nextPageToken").asText(null);
            nextCursor = response.path("nextSyncToken").asText(null);
        } while (page != null);
        if (nextCursor == null) {
            throw new IllegalStateException("Missing Google Calendar sync token");
        }
        String fuso = fusoCalendario;
        transaction.executeWithoutResult(status -> aplicar(eventos, token == null, fuso));
        cursor = nextCursor;
    }

    private void aplicar(List<JsonNode> eventos, boolean completa, String fuso) {
        Set<String> idsRemotos = new HashSet<>();
        for (JsonNode evento : eventos) {
            String id = evento.path("id").asText();
            if (id.isBlank()) {
                continue;
            }
            if (eventoDaOs(id)) {
                if (!"cancelled".equals(evento.path("status").asText())) {
                    reenfileirarOsComDatasDesatualizadas(id, evento);
                }
                continue;
            }
            idsRemotos.add(id);
            if (pendenciaExiste(id)) {
                continue;
            }
            if ("cancelled".equals(evento.path("status").asText())) {
                excluirCopia(id);
            } else if (!evento.has("recurrence") && !evento.has("recurringEventId")
                    && "default".equals(evento.path("eventType").asText("default"))) {
                salvarCopia(evento, id, fuso);
            }
        }
        if (completa) {
            List<String> locais = jdbc.queryForList(
                    "SELECT google_event_id FROM agendamentos WHERE google_event_id IS NOT NULL", String.class);
            for (String id : locais) {
                if (!idsRemotos.contains(id)) {
                    excluirCopia(id);
                }
            }
        }
        jdbc.update("UPDATE agenda_google_conexao SET sincronizado_em = UTC_TIMESTAMP() WHERE id = 1");
    }

    private void reenfileirarOsComDatasDesatualizadas(String id, JsonNode evento) {
        jdbc.update("""
                INSERT INTO agenda_google_pendencias (google_event_id, versao, excluir)
                SELECT os.google_event_id, UUID(), FALSE
                FROM ordens_servico os
                WHERE os.google_event_id = ? AND os.status_atendimento <> 4
                  AND os.prazo_previsto > os.data_inicio
                  AND (DATE_FORMAT(os.data_inicio, '%Y-%m-%d') <> ?
                       OR DATE_FORMAT(DATE_ADD(DATE(GREATEST(os.data_inicio,
                           CASE WHEN os.status_atendimento IN (3,6) THEN COALESCE(os.data_fim, os.tma_finalizado_em, os.prazo_previsto)
                                ELSE os.prazo_previsto END)), INTERVAL 1 DAY), '%Y-%m-%d') <> ?)
                ON DUPLICATE KEY UPDATE google_event_id = agenda_google_pendencias.google_event_id
                """, id, evento.path("start").path("date").asText(), evento.path("end").path("date").asText());
    }

    private boolean pendenciaExiste(String id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM agenda_google_pendencias WHERE google_event_id = ?)", Boolean.class, id));
    }

    private void excluirCopia(String id) {
        jdbc.update("""
                DELETE FROM agendamentos WHERE google_event_id = ? AND NOT EXISTS
                    (SELECT 1 FROM agenda_google_pendencias WHERE google_event_id = ?)
                """, id, id);
    }

    private void salvarCopia(JsonNode evento, String id, String fusoCalendario) {
        JsonNode inicio = evento.path("start");
        JsonNode fim = evento.path("end");
        boolean diaInteiro = inicio.hasNonNull("date");
        if (inicio.isMissingNode() || fim.isMissingNode()) {
            return;
        }
        String fuso = inicio.path("timeZone").asText(fusoCalendario);
        ZoneId zona;
        try {
            zona = ZoneId.of(fuso);
        } catch (DateTimeException e) {
            zona = ZoneId.of(FUSO_PADRAO);
        }
        LocalDateTime de = lerHorario(inicio, diaInteiro, zona);
        LocalDateTime ate = lerHorario(fim, diaInteiro, zona);
        String titulo = limitar(evento.path("summary").asText("Evento do Google Calendar"), 150);
        String detalhes = limitar(evento.path("description").asText(""), 16000);
        String local = limitar(evento.path("location").asText(""), 255);
        String cor = evento.path("colorId").asText("");
        String corGoogle = cor.matches("[1-9]|1[01]") ? cor : null;

        List<Integer> existentes = jdbc.queryForList(
                "SELECT id FROM agendamentos WHERE google_event_id = ? FOR UPDATE", Integer.class, id);
        if (existentes.isEmpty()) {
            jdbc.update("""
                    INSERT INTO agendamentos
                    (google_event_id, titulo, tipo_tarefa, data_agendamento, data_fim, fuso_horario, dia_inteiro, detalhes, local_evento, cor_google)
                    SELECT ?, ?, 'Google Calendar', ?, ?, ?, ?, ?, ?, ?
                    WHERE NOT EXISTS (SELECT 1 FROM agenda_google_pendencias WHERE google_event_id = ?)
                    """, id, titulo, de, ate, zona.getId(), diaInteiro, detalhes, local, corGoogle, id);
        } else {
            jdbc.update("""
                    UPDATE agendamentos SET titulo = ?, data_agendamento = ?, data_fim = ?,
                       fuso_horario = ?, dia_inteiro = ?, detalhes = ?, local_evento = ?, cor_google = ?
                    WHERE id = ? AND NOT EXISTS (SELECT 1 FROM agenda_google_pendencias WHERE google_event_id = ?)
                    """, titulo, de, ate, zona.getId(), diaInteiro, detalhes, local, corGoogle, existentes.getFirst(), id);
        }
    }

    private LocalDateTime lerHorario(JsonNode time, boolean diaInteiro, ZoneId zona) {
        return diaInteiro ? LocalDate.parse(time.path("date").asText()).atStartOfDay()
                : OffsetDateTime.parse(time.path("dateTime").asText()).atZoneSameInstant(zona).toLocalDateTime();
    }

    private String limitar(String valor, int limite) {
        int count = valor.codePointCount(0, valor.length());
        return count <= limite ? valor : valor.substring(0, valor.offsetByCodePoints(0, limite));
    }

    private record Pendencia(String evento, String versao, boolean excluir, int tentativas) {}
}
