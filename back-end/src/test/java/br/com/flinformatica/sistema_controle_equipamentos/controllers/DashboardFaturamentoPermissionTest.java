package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.flinformatica.sistema_controle_equipamentos.config.CorsConfig;
import br.com.flinformatica.sistema_controle_equipamentos.config.JwtAuthenticationFilter;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.CustomAccessDeniedHandler;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.CustomAuthenticationEntryPoint;
import br.com.flinformatica.sistema_controle_equipamentos.services.DashboardService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;

@WebMvcTest(controllers = DashboardController.class)
@Import({ CorsConfig.class, JwtAuthenticationFilter.class, CustomAccessDeniedHandler.class, CustomAuthenticationEntryPoint.class })
class DashboardFaturamentoPermissionTest {
	private static final String ROTA = "/dashboard/retornar-faturamento-periodo?inicio=2026-01-01&fim=2026-01-31";

	@Autowired MockMvc mvc;
	@MockitoBean DashboardService service;
	@MockitoBean JwtUtils jwt;

	@Test
	void adminConsultaFaturamento() throws Exception {
		mvc.perform(get(ROTA).with(user("teste").roles("ADMIN"))).andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "DEV", "COMERCIAL", "USER", "CLIENTE" })
	void demaisPerfisNaoConsultam(String perfil) throws Exception {
		mvc.perform(get(ROTA).with(user("teste").roles(perfil))).andExpect(status().isForbidden());
	}
}
