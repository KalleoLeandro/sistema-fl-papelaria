package br.com.flinformatica.sistema_controle_equipamentos.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class SwaggerConfigTest {

	@Test
	void deveMontarOpenApiComBearerAuth() {
		var openApi = new SwaggerConfig().customOpenAPI();

		assertEquals("Sistema Controle Equipamentos API", openApi.getInfo().getTitle());
		assertEquals("v1", openApi.getInfo().getVersion());
		assertEquals("FL Informatica", openApi.getInfo().getContact().getName());
		assertNotNull(openApi.getComponents().getSecuritySchemes().get("bearerAuth"));
		assertEquals("bearer", openApi.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
		assertEquals(1, openApi.getSecurity().size());
	}
}
