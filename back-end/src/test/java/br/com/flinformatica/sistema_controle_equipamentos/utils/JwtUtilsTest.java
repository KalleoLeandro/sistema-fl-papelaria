package br.com.flinformatica.sistema_controle_equipamentos.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

class JwtUtilsTest {

	private JwtUtils jwtUtils;

	@BeforeEach
	void setUp() {
		jwtUtils = new JwtUtils();
		jwtUtils.JWT_TOKEN_VALIDITY = 60_000L;
		jwtUtils.JWT_REFRESH_TOKEN_VALIDITY = 120_000L;
		ReflectionTestUtils.setField(jwtUtils, "secret",
				"segredo-super-seguro-para-testes-unitarios-do-sistema-controle");
	}

	@Test
	void deveGerarValidarELerClaimsDoAccessToken() throws Exception {
		String token = jwtUtils.generateAccessToken("Maria", "maria.login", "ADMIN");

		assertTrue(jwtUtils.validateToken(token));
		assertTrue(jwtUtils.validateAccessToken(token));
		assertFalse(jwtUtils.validateRefreshToken(token));
		assertEquals("Maria", jwtUtils.getUsernameFromToken(token));
		assertEquals("maria.login", jwtUtils.getLoginFromToken(token));
		assertEquals("ADMIN", jwtUtils.getRolesFromToken(token));
		assertEquals("access", jwtUtils.getTokenType(token));
		assertNotNull(jwtUtils.getExpirationDateFromToken(token));
	}

	@Test
	void deveGerarRefreshTokenComTipoCorreto() throws Exception {
		String token = jwtUtils.generateRefreshToken("Maria", "maria.login", "DEV");

		assertTrue(jwtUtils.validateToken(token));
		assertTrue(jwtUtils.validateRefreshToken(token));
		assertFalse(jwtUtils.validateAccessToken(token));
		assertEquals("refresh", jwtUtils.getTokenType(token));
	}

	@Test
	void deveCriarAutenticacaoComRolePrefixada() throws Exception {
		String token = jwtUtils.generateAccessToken("Maria", "maria.login", "COMERCIAL");

		Authentication authentication = jwtUtils.getAuthentication(token);

		assertEquals("maria.login", authentication.getPrincipal());
		assertEquals(List.of(new SimpleGrantedAuthority("ROLE_COMERCIAL")), authentication.getAuthorities().stream().toList());
	}

	@Test
	void deveResolverTokenDoCookieOuDoHeader() {
		MockHttpServletRequest requestComCookie = new MockHttpServletRequest();
		requestComCookie.setCookies(new jakarta.servlet.http.Cookie(JwtUtils.ACCESS_COOKIE_NAME, "Bearer token-cookie"));

		MockHttpServletRequest requestComHeader = new MockHttpServletRequest();
		requestComHeader.addHeader("Authorization", "Bearer token-header");

		assertEquals("token-cookie", jwtUtils.resolveToken(requestComCookie));
		assertEquals("token-header", jwtUtils.resolveToken(requestComHeader));
		assertNull(jwtUtils.resolveRefreshToken(requestComHeader));
	}

	@Test
	void deveSanitizarBearerEInvalidarTokenMalformado() {
		assertEquals("abc123", jwtUtils.sanitizeToken("Bearer abc123"));
		assertEquals("abc123", jwtUtils.sanitizeToken("abc123"));
		assertFalse(jwtUtils.validateToken("token-invalido"));
	}
}
