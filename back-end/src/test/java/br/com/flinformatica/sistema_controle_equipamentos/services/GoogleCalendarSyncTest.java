package br.com.flinformatica.sistema_controle_equipamentos.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import br.com.flinformatica.sistema_controle_equipamentos.repositories.AgendamentoRepository;

class GoogleCalendarSyncTest {
    @Test
    void exportaOsComoEventoDeDiaInteiroIncluindoODiaDoPrazo() throws Exception {
        String id = "sceosabc";
        GoogleCalendarClient google = mock(GoogleCalendarClient.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        GoogleCalendarSync sync = new GoogleCalendarSync(google, jdbc,
                mock(AgendamentoRepository.class), new ObjectMapper(), mock(TransactionTemplate.class));
        when(google.connected()).thenReturn(true, false);

        ResultSet pendencia = mock(ResultSet.class);
        when(pendencia.getString(1)).thenReturn(id);
        when(pendencia.getString(2)).thenReturn("versao");
        when(jdbc.query(contains("ORDER BY tentar_em"), any(RowMapper.class))).thenAnswer(
                chamada -> List.of(chamada.<RowMapper<?>>getArgument(1).mapRow(pendencia, 0)));

        ResultSet os = mock(ResultSet.class);
        when(os.getString("google_event_id")).thenReturn(id);
        when(os.getInt("id")).thenReturn(123);
        when(os.getObject("data_inicio", LocalDateTime.class)).thenReturn(LocalDateTime.of(2026, 11, 24, 16, 30));
        when(os.getObject("prazo_previsto", LocalDateTime.class)).thenReturn(LocalDateTime.of(2026, 11, 27, 17, 0));
        when(jdbc.query(contains("FROM ordens_servico"), any(RowMapper.class), eq(id))).thenAnswer(
                chamada -> List.of(chamada.<RowMapper<?>>getArgument(1).mapRow(os, 0)));

        sync.sincronizar();

        ArgumentCaptor<ObjectNode> corpo = ArgumentCaptor.forClass(ObjectNode.class);
        verify(google).upsert(eq(id), corpo.capture());
        assertEquals("OS #123", corpo.getValue().path("summary").asText());
        assertEquals("2026-11-24", corpo.getValue().path("start").path("date").asText());
        assertEquals("2026-11-28", corpo.getValue().path("end").path("date").asText());
        assertFalse(corpo.getValue().path("start").hasNonNull("dateTime"));
    }
}

