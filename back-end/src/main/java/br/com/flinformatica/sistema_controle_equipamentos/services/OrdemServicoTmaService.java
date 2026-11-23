package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrdemServicoTmaService {
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final JdbcTemplate jdbc;
    private final AvulsoRepository ordens;
    private final CurrentUserService usuario;

    public List<TmaDiario> ultimosTrintaDias() {
        LocalDate hoje = LocalDate.now(FUSO);
        var dias = jdbc.query("""
                SELECT DATE(tma_finalizado_em) AS dia, ROUND(AVG(tma_segundos)) AS media, COUNT(*) AS total
                FROM ordens_servico
                WHERE status_atendimento IN (3, 6) AND tma_segundos >= 0
                  AND tma_finalizado_em >= ? AND tma_finalizado_em < ?
                GROUP BY dia ORDER BY dia
                """, (rs, row) -> new TmaDiario(rs.getObject("dia", LocalDate.class),
                        rs.getLong("media"), rs.getLong("total")),
                hoje.minusDays(29).atStartOfDay(), hoje.plusDays(1).atStartOfDay()).stream()
                .collect(Collectors.toMap(TmaDiario::dia, Function.identity()));
        return hoje.minusDays(29).datesUntil(hoje.plusDays(1))
                .map(dia -> dias.getOrDefault(dia, new TmaDiario(dia, null, 0))).toList();
    }

    public List<Bloqueio> historico(int id) {
        return jdbc.query("""
                SELECT id, motivo, inicio, fim, bloqueado_por, desbloqueado_por
                FROM ordem_servico_bloqueios WHERE id_ordem_servico = ? ORDER BY inicio DESC, id DESC
                """, (rs, row) -> new Bloqueio(rs.getLong("id"), rs.getString("motivo"),
                        rs.getObject("inicio", LocalDateTime.class), rs.getObject("fim", LocalDateTime.class),
                        rs.getInt("bloqueado_por"), rs.getObject("desbloqueado_por", Integer.class)), id);
    }

    @Transactional
    public void bloquear(int id, String motivo) {
        if (motivo == null || motivo.isBlank() || motivo.strip().length() > 500) {
            throw new DefaultErrorException("Informe um motivo de bloqueio com ate 500 caracteres.", HttpStatus.BAD_REQUEST);
        }
        ordens.bloquear(id);
        Integer status = jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id = ?", Integer.class, id);
        if (!List.of(1, 2, 5).contains(status)) {
            throw new DefaultErrorException("Somente OS abertas podem ser bloqueadas.", HttpStatus.CONFLICT);
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM ordem_servico_bloqueios WHERE id_ordem_servico = ? AND ativo = 1)", Boolean.class, id))) {
            throw new DefaultErrorException("A OS ja tem um bloqueio ativo.", HttpStatus.CONFLICT);
        }
        jdbc.update("""
                INSERT INTO ordem_servico_bloqueios (id_ordem_servico, motivo, inicio, bloqueado_por)
                VALUES (?, ?, os_horario_local(), ?)
                """, id, motivo.strip(), usuario.buscarIdUsuarioAtual());
    }

    @Transactional
    public void desbloquear(int id) {
        ordens.bloquear(id);
        int alterados = jdbc.update("""
                UPDATE ordem_servico_bloqueios
                SET fim = GREATEST(inicio, os_horario_local()), desbloqueado_por = ?
                WHERE id_ordem_servico = ? AND ativo = 1
                """, usuario.buscarIdUsuarioAtual(), id);
        if (alterados == 0) {
            throw new DefaultErrorException("A OS nao tem bloqueio ativo.", HttpStatus.CONFLICT);
        }
    }

    public record TmaDiario(LocalDate dia, Long media_segundos, long total) {}
    public record Bloqueio(long id, String motivo, LocalDateTime inicio, LocalDateTime fim,
            int bloqueado_por, Integer desbloqueado_por) {}
}
