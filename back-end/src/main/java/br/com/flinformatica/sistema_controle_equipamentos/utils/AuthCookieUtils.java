package br.com.flinformatica.sistema_controle_equipamentos.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;

@Component
public class AuthCookieUtils {

	@Value("${jwt.token.validity}")
	private long accessTokenValidity;

	@Value("${jwt.refresh-token.validity}")
	private long refreshTokenValidity;

	@Value("${jwt.cookie.secure:false}")
	private boolean secureCookie;

	@Value("${jwt.cookie.same-site:Lax}")
	private String sameSite;

	public void writeAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
		response.addHeader(HttpHeaders.SET_COOKIE, buildCookie(JwtUtils.ACCESS_COOKIE_NAME, accessToken, accessTokenValidity).toString());
		response.addHeader(HttpHeaders.SET_COOKIE, buildCookie(JwtUtils.REFRESH_COOKIE_NAME, refreshToken, refreshTokenValidity).toString());
	}

	public void clearAuthCookies(HttpServletResponse response) {
		response.addHeader(HttpHeaders.SET_COOKIE, clearCookie(JwtUtils.ACCESS_COOKIE_NAME).toString());
		response.addHeader(HttpHeaders.SET_COOKIE, clearCookie(JwtUtils.REFRESH_COOKIE_NAME).toString());
	}

	private ResponseCookie buildCookie(String name, String value, long validityMillis) {
		return ResponseCookie.from(name, value)
				.httpOnly(true)
				.secure(secureCookie)
				.sameSite(sameSite)
				.path("/")
				.maxAge(validityMillis / 1000)
				.build();
	}

	private ResponseCookie clearCookie(String name) {
		return ResponseCookie.from(name, "")
				.httpOnly(true)
				.secure(secureCookie)
				.sameSite(sameSite)
				.path("/")
				.maxAge(0)
				.build();
	}
}
