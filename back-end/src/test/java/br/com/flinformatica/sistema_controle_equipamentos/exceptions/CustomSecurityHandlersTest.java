package br.com.flinformatica.sistema_controle_equipamentos.exceptions;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.PrintWriter;
import java.io.StringWriter;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

class CustomSecurityHandlersTest {

	@Test
	void deveEscreverRespostaDeAcessoNegado() throws Exception {
		CustomAccessDeniedHandler handler = new CustomAccessDeniedHandler();
		HttpServletRequest request = mock(HttpServletRequest.class);
		HttpServletResponse response = mock(HttpServletResponse.class);
		StringWriter content = new StringWriter();

		when(request.getRequestURI()).thenReturn("/empresa/1");
		when(response.getWriter()).thenReturn(new PrintWriter(content));

		handler.handle(request, response, new AccessDeniedException("negado"));

		verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
		verify(response).setContentType("application/json");
		assertTrue(content.toString().contains("\"status\": 403"));
		assertTrue(content.toString().contains("/empresa/1"));
	}

	@Test
	void deveEscreverRespostaDeNaoAutenticado() throws Exception {
		CustomAuthenticationEntryPoint entryPoint = new CustomAuthenticationEntryPoint();
		HttpServletRequest request = mock(HttpServletRequest.class);
		HttpServletResponse response = mock(HttpServletResponse.class);
		StringWriter content = new StringWriter();

		when(request.getRequestURI()).thenReturn("/dashboard");
		when(response.getWriter()).thenReturn(new PrintWriter(content));

		entryPoint.commence(request, response, new BadCredentialsException("expirada"));

		verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		verify(response).setContentType("application/json");
		assertTrue(content.toString().contains("\"status\": 401"));
		assertTrue(content.toString().contains("/dashboard"));
	}
}
