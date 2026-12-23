package br.com.flinformatica.sistema_controle_equipamentos.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class SwaggerConfigTest {

	@Test
	void deveMontarOpenApiComBearerAuth() {
		var openApi = new SwaggerConfig().customOpenAPI();

		assertEquals("Sistema FL Papelaria API", openApi.getInfo().getTitle());
		assertEquals("1.0.0", openApi.getInfo().getVersion());
		assertEquals("FL Papelaria", openApi.getInfo().getContact().getName());
		assertNotNull(openApi.getComponents().getSecuritySchemes().get("bearerAuth"));
		assertEquals("bearer", openApi.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
		assertEquals(1, openApi.getSecurity().size());
	}
}
