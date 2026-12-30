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

@SpringJUnitConfig(TemaSistemaPermissionTest.Config.class)
class TemaSistemaPermissionTest {
    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean JdbcTemplate jdbc() { return mock(JdbcTemplate.class); }
        @Bean TemaSistemaController controller(JdbcTemplate jdbc) { return new TemaSistemaController(jdbc, new com.fasterxml.jackson.databind.ObjectMapper()); }
    }

    @Autowired TemaSistemaController controller;


    private TemaSistemaController.Tema tema(Map<String,String> cores) {
        return new TemaSistemaController.Tema("Sistema", "Empresa", "", "", "", cores, Map.of());
    }

    @Test
    void loginPodeLerSemAlterar() throws Exception {
        assertEquals("Sistema FL Papelaria", controller.consultar().titulo());
        assertThrows(org.springframework.security.authentication.AuthenticationCredentialsNotFoundException.class,
            () -> controller.salvar(tema(Map.of())));
    }

    @Test @WithMockUser(roles = {"COMERCIAL", "USER", "CLIENTE"})
    void perfisComunsNaoAlteram() {
        assertThrows(AccessDeniedException.class, () -> controller.salvar(tema(Map.of())));
    }

    @Test @WithMockUser(roles = "ADMIN")
    void administradorConfigura() throws Exception {
        controller.salvar(tema(Map.of("fundo", "#123abc")));
    }

    @Test @WithMockUser(roles = "DEV")
    void devConfiguraComValidacao() throws Exception {
        controller.salvar(tema(Map.of()));
        assertThrows(br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException.class,
            () -> controller.salvar(tema(Map.of("fundo", "url(x)"))));
    }
}
