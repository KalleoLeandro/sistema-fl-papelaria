package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class AtualizacoesService {
    private static final long DURACAO_CONEXAO_MS = 120_000L;
    private final Set<Conexao> conexoes = ConcurrentHashMap.newKeySet();
    private final Set<Alteracao> pendentes = new HashSet<>();
    private final JdbcTemplate jdbc;

    public AtualizacoesService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public SseEmitter conectar(Integer empresa) throws IOException {
        var emitter = new SseEmitter(DURACAO_CONEXAO_MS);
        var conexao = new Conexao(empresa, emitter);
        emitter.onCompletion(() -> conexoes.remove(conexao));
        emitter.onTimeout(emitter::complete);
        emitter.onError(erro -> conexoes.remove(conexao));
        emitter.send(SseEmitter.event().comment("conectado").reconnectTime(3000));
        conexoes.add(conexao);
        return emitter;
    }

    public void equipe(String modulo) {
        enfileirar(new Alteracao(null, modulo));
    }

    public void empresa(int empresa) {
        var alteracao = new Alteracao(empresa, "chamados");
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    enfileirar(alteracao);
                }
            });
        } else {
            enfileirar(alteracao);
        }
    }

    public void ordem(int os) {
        if (conexoes.stream().noneMatch(conexao -> conexao.empresa() != null)) return;
        try {
            jdbc.queryForList("""
                    SELECT id_empresa FROM ordens_servico
                    WHERE id=? AND id_chamado IS NOT NULL AND id_empresa IS NOT NULL
                    """, Integer.class, os).forEach(this::empresa);
        } catch (DataAccessException erro) {
            LoggerFactory.getLogger(AtualizacoesService.class).warn(
                    "Não foi possível sinalizar a atualização da OS {}", os, erro);
        }
    }

    private void enfileirar(Alteracao alteracao) {
        synchronized (pendentes) {
            pendentes.add(alteracao);
        }
    }

    @Scheduled(fixedDelay = 400)
    public void distribuir() {
        Set<Alteracao> alteracoes;
        synchronized (pendentes) {
            if (pendentes.isEmpty()) return;
            alteracoes = Set.copyOf(pendentes);
            pendentes.clear();
        }
        for (var conexao : conexoes) {
            var modulos = alteracoes.stream()
                    .filter(alteracao -> java.util.Objects.equals(conexao.empresa(), alteracao.empresa()))
                    .map(Alteracao::modulo).toList();
            if (!modulos.isEmpty()) enviar(conexao, SseEmitter.event().name("alteracoes").data(modulos));
        }
    }

    @Scheduled(fixedDelay = 20_000)
    public void manterConexoes() {
        for (var conexao : conexoes) enviar(conexao, SseEmitter.event().comment("ping"));
    }

    private void enviar(Conexao conexao, SseEmitter.SseEventBuilder evento) {
        try {
            conexao.emitter().send(evento);
        } catch (IOException erro) {
            // O servlet finaliza a resposta quando ocorre uma falha de rede.
            conexoes.remove(conexao);
        } catch (IllegalStateException erro) {
            conexoes.remove(conexao);
            conexao.emitter().complete();
        }
    }

    private record Conexao(Integer empresa, SseEmitter emitter) {}
    private record Alteracao(Integer empresa, String modulo) {}
}
