package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import lombok.RequiredArgsConstructor;

/** Ordem do menu lateral escolhida por cada usuário. */
@RestController
@RequestMapping("/menu/ordem")
@RequiredArgsConstructor
public class MenuController {
    private final JdbcTemplate jdbc;
    private final CurrentUserService usuario;

    @GetMapping
    public List<String> buscar() {
        return jdbc.queryForList("SELECT ordem FROM usuario_menu WHERE id_usuario = ?", String.class,
                usuario.buscarIdUsuarioAtual()).stream().findFirst()
                .map(ordem -> List.of(ordem.split(","))).orElse(List.of());
    }

    @PutMapping
    public ResponseEntity<Void> salvar(@RequestBody List<String> itens) {
        if (itens.isEmpty() || itens.size() > 30 || itens.stream().distinct().count() != itens.size()
                || itens.stream().anyMatch(item -> item == null || !item.matches("[a-z/-]{1,50}"))) {
            throw new DefaultErrorException("Ordem do menu inválida.", HttpStatus.BAD_REQUEST);
        }
        String ordem = String.join(",", itens);
        jdbc.update("""
                INSERT INTO usuario_menu (id_usuario, ordem) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE ordem = ?
                """, usuario.buscarIdUsuarioAtual(), ordem, ordem);
        return ResponseEntity.noContent().build();
    }
}
