package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/agendamento/tipos")
@RequiredArgsConstructor
public class TipoAgendamentoController {
    private final JdbcTemplate jdbc;

    public record Tipo(String nome) {}

    @GetMapping
    public List<String> listar() {
        return jdbc.queryForList("SELECT nome FROM tipos_agendamento WHERE ativo ORDER BY nome", String.class);
    }

    @PostMapping
    public Tipo adicionar(@RequestBody Tipo tipo) {
        String nome = validarNome(tipo);
        jdbc.update("""
                INSERT INTO tipos_agendamento (nome) VALUES (?)
                ON DUPLICATE KEY UPDATE ativo = TRUE
                """, nome);
        return new Tipo(jdbc.queryForObject("SELECT nome FROM tipos_agendamento WHERE nome = ?", String.class, nome));
    }

    @PutMapping
    @Transactional
    public Tipo editar(@RequestParam String anterior, @RequestBody Tipo tipo) {
        String nome = validarNome(tipo);
        String atual = jdbc.queryForList(
                "SELECT nome FROM tipos_agendamento WHERE nome = ? AND ativo FOR UPDATE", String.class, anterior)
                .stream().findFirst()
                .orElseThrow(() -> new DefaultErrorException("Tipo de agendamento n?o encontrado.", HttpStatus.NOT_FOUND));

        if (atual.equals(nome)) {
            return new Tipo(atual);
        }

        List<String> destino = jdbc.queryForList(
                "SELECT nome FROM tipos_agendamento WHERE nome = ?", String.class, nome);
        if (destino.contains(atual)) {
            jdbc.update("UPDATE tipos_agendamento SET nome = ? WHERE nome = ?", nome, atual);
        } else {
            try {
                int reativados = jdbc.update("UPDATE tipos_agendamento SET nome = ?, ativo = TRUE WHERE nome = ? AND NOT ativo", nome, nome);
                if (reativados == 0) {
                    jdbc.update("INSERT INTO tipos_agendamento (nome) VALUES (?)", nome);
                }
            } catch (DuplicateKeyException exception) {
                throw new DefaultErrorException("J? existe um tipo com esse nome.", HttpStatus.CONFLICT);
            }
            // Mant?m o nome anterior inativo para que uma migra??o repetida n?o o reintroduza.
            jdbc.update("UPDATE tipos_agendamento SET ativo = FALSE WHERE nome = ?", atual);
        }

        jdbc.update("UPDATE agendamentos SET tipo_tarefa = ? WHERE tipo_tarefa = ?", nome, atual);
        return new Tipo(nome);
    }

    private String validarNome(Tipo tipo) {
        String nome = tipo.nome() == null ? "" : tipo.nome().strip();
        if (nome.isEmpty() || nome.length() > 100) {
            throw new DefaultErrorException("Informe um tipo de agendamento com at? 100 caracteres.", HttpStatus.BAD_REQUEST);
        }
        return nome;
    }
}
