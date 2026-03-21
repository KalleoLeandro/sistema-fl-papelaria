package br.com.flinformatica.sistema_controle_equipamentos.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

class JwtAuthenticationFilterTest {

	@AfterEach
	void cleanUp() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void deveAutenticarUsuarioQuandoTokenForValido() throws ServletException, IOException, Exception {
		JwtUtils jwtUtils = mock(JwtUtils.class);
		FilterChain filterChain = mock(FilterChain.class);
		JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtils);
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();
		UsernamePasswordAuthenticationToken authentication =
				new UsernamePasswordAuthenticationToken("maria.login", null, List.of());

		when(jwtUtils.resolveToken(request)).thenReturn("token");
		when(jwtUtils.validateAccessToken("token")).thenReturn(true);
		when(jwtUtils.getAuthentication("token")).thenReturn(authentication);

		filter.doFilterInternal(request, response, filterChain);

		assertEquals(authentication, SecurityContextHolder.getContext().getAuthentication());
		verify(filterChain).doFilter(request, response);
	}

	@Test
	void deveSeguirFluxoSemAutenticacaoQuandoTokenForInvalido() throws ServletException, IOException, Exception {
		JwtUtils jwtUtils = mock(JwtUtils.class);
		FilterChain filterChain = mock(FilterChain.class);
		JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtils);
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();

		when(jwtUtils.resolveToken(request)).thenReturn("token");
		when(jwtUtils.validateAccessToken("token")).thenReturn(false);

		filter.doFilterInternal(request, response, filterChain);

		assertNull(SecurityContextHolder.getContext().getAuthentication());
		verify(filterChain).doFilter(request, response);
	}

	@Test
	void deveLancarErroPadraoQuandoOcorrerExcecaoInterna() throws Exception {
		JwtUtils jwtUtils = mock(JwtUtils.class);
		FilterChain filterChain = mock(FilterChain.class);
		JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtils);
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();

		when(jwtUtils.resolveToken(request)).thenThrow(new RuntimeException("falha"));

		DefaultErrorException exception =
				assertThrows(DefaultErrorException.class, () -> filter.doFilterInternal(request, response, filterChain));

		assertEquals("Erro interno do servidor", exception.getMessage());
	}
}
