package br.com.flinformatica.sistema_controle_equipamentos.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

class AuthCookieUtilsTest {

	private AuthCookieUtils authCookieUtils;

	@BeforeEach
	void setUp() {
		authCookieUtils = new AuthCookieUtils();
		ReflectionTestUtils.setField(authCookieUtils, "accessTokenValidity", 60_000L);
		ReflectionTestUtils.setField(authCookieUtils, "refreshTokenValidity", 120_000L);
		ReflectionTestUtils.setField(authCookieUtils, "secureCookie", true);
		ReflectionTestUtils.setField(authCookieUtils, "sameSite", "Strict");
	}

	@Test
	void deveEscreverCookiesDeAutenticacao() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		authCookieUtils.writeAuthCookies(response, "access-token", "refresh-token");

		List<String> cookies = response.getHeaders(HttpHeaders.SET_COOKIE);
		assertEquals(2, cookies.size());
		assertTrue(cookies.get(0).contains(JwtUtils.ACCESS_COOKIE_NAME + "=access-token"));
		assertTrue(cookies.get(0).contains("Max-Age=60"));
		assertTrue(cookies.get(0).contains("SameSite=Strict"));
		assertTrue(cookies.get(0).contains("Secure"));
		assertTrue(cookies.get(1).contains(JwtUtils.REFRESH_COOKIE_NAME + "=refresh-token"));
		assertTrue(cookies.get(1).contains("Max-Age=120"));
	}

	@Test
	void deveLimparCookiesDeAutenticacao() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		authCookieUtils.clearAuthCookies(response);

		List<String> cookies = response.getHeaders(HttpHeaders.SET_COOKIE);
		assertEquals(2, cookies.size());
		assertTrue(cookies.stream().allMatch(cookie -> cookie.contains("Max-Age=0")));
		assertTrue(cookies.stream().allMatch(cookie -> cookie.contains("Path=/")));
	}
}
