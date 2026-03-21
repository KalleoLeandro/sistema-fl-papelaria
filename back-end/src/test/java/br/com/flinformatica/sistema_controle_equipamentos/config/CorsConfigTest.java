package br.com.flinformatica.sistema_controle_equipamentos.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class CorsConfigTest {

	@Test
	void deveConfigurarCorsComOrigensFiltradas() throws Exception {
		CorsConfig config = new CorsConfig();
		Field allowedOrigins = CorsConfig.class.getDeclaredField("allowedOrigins");
		allowedOrigins.setAccessible(true);
		allowedOrigins.set(config, "http://localhost:4200, ,https://app.example.com");

		CorsConfigurationSource source = config.corsConfigurationSource();
		CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/dashboard"));

		assertEquals(2, cors.getAllowedOriginPatterns().size());
		assertTrue(cors.getAllowedOriginPatterns().contains("http://localhost:4200"));
		assertTrue(cors.getAllowedOriginPatterns().contains("https://app.example.com"));
		assertEquals(5, cors.getAllowedMethods().size());
		assertEquals("*", cors.getAllowedHeaders().get(0));
		assertTrue(Boolean.TRUE.equals(cors.getAllowCredentials()));
	}
}
