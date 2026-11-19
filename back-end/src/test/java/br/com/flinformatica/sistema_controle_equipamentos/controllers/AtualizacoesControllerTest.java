package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import br.com.flinformatica.sistema_controle_equipamentos.config.CorsConfig;
import br.com.flinformatica.sistema_controle_equipamentos.config.JwtAuthenticationFilter;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.CustomAccessDeniedHandler;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.CustomAuthenticationEntryPoint;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService;
import br.com.flinformatica.sistema_controle_equipamentos.services.PortalChamadoService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;

@WebMvcTest(AtualizacoesController.class)
@Import({CorsConfig.class, JwtAuthenticationFilter.class, CustomAccessDeniedHandler.class,
        CustomAuthenticationEntryPoint.class, AtualizacoesService.class})
class AtualizacoesControllerTest {
    @Autowired MockMvc mvc;
    @Autowired AtualizacoesService atualizacoes;
    @MockitoBean PortalChamadoService portal;
    @MockitoBean JdbcTemplate jdbc;
    @MockitoBean JwtUtils jwt;

    @Test
    void publicaAlteracoesParaEquipeEParaEmpresaCorreta() throws Exception {
        var equipe = mvc.perform(get("/eventos").with(user("equipe").roles("ADMIN")))
                .andExpect(request().asyncStarted()).andReturn();
        when(portal.contexto()).thenReturn(Map.of("id_empresa", 10), Map.of("id_empresa", 20));
        var empresa = mvc.perform(get("/portal/eventos").with(user("empresa-a").roles("CLIENTE")))
                .andExpect(request().asyncStarted()).andReturn();
        var outra = mvc.perform(get("/portal/eventos").with(user("empresa-b").roles("CLIENTE")))
                .andExpect(request().asyncStarted()).andReturn();

        try {
            atualizacoes.equipe("avulso");
            atualizacoes.empresa(10);
            atualizacoes.distribuir();
            org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(2)).untilAsserted(() -> {
                assertTrue(equipe.getResponse().getContentAsString().contains("data:[\"avulso\"]"));
                assertTrue(empresa.getResponse().getContentAsString().contains("data:[\"chamados\"]"));
            });
            assertFalse(outra.getResponse().getContentAsString().contains("event:alteracoes"));
            assertFalse(empresa.getResponse().getContentAsString().contains("avulso"));
            assertFalse(equipe.getResponse().getContentAsString().contains("chamados"));
        } finally {
            equipe.getRequest().getAsyncContext().complete();
            empresa.getRequest().getAsyncContext().complete();
            outra.getRequest().getAsyncContext().complete();
        }
    }

    @Test
    void exigeSessaoEImpedeAcessoAoCanalDeOutroPerfil() throws Exception {
        mvc.perform(get("/eventos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/eventos").with(user("cliente").roles("CLIENTE"))).andExpect(status().isForbidden());
        mvc.perform(get("/portal/eventos").with(user("equipe").roles("ADMIN"))).andExpect(status().isForbidden());
    }
}
