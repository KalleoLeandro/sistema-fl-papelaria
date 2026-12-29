package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(TextosPdfPermissionTest.Config.class)
class TextosPdfPermissionTest {
    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean JdbcTemplate jdbc() { return mock(JdbcTemplate.class); }
        @Bean TextosPdfController controller(JdbcTemplate jdbc) { return new TextosPdfController(jdbc); }
    }

    @Autowired TextosPdfController controller;

    @Test
    @WithMockUser(roles = "COMERCIAL")
    void comercialLeMasNaoAltera() {
        assertEquals(3, controller.buscar().size());
        assertThrows(AccessDeniedException.class, () -> controller.salvar(Map.of()));
    }

    @Test
    @WithMockUser(roles = "USER")
    void usuarioLeMasNaoAltera() {
        assertEquals(3, controller.buscar().size());
        assertThrows(AccessDeniedException.class, () -> controller.salvar(Map.of()));
    }

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clienteNaoLe() {
        assertThrows(AccessDeniedException.class, () -> controller.buscar());
    }
}
