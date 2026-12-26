package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;

class MenuControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final CurrentUserService usuario = mock(CurrentUserService.class);
    private final MenuController controller = new MenuController(jdbc, usuario);

    @Test
    void gravaParaOUsuarioAtual() {
        when(usuario.buscarIdUsuarioAtual()).thenReturn(7);
        controller.salvar(List.of("compras", "comercial/vendas/listar"));
        String ordem = "compras,comercial/vendas/listar";
        verify(jdbc).update(anyString(), eq(7), eq(ordem), eq(ordem));
    }

    @Test
    void recusaItensInvalidosOuRepetidos() {
        for (var itens : List.of(List.<String>of(), List.of("a,b"), List.of("agenda", "agenda"))) {
            assertThrows(DefaultErrorException.class, () -> controller.salvar(itens));
        }
        verifyNoInteractions(jdbc);
    }
}
