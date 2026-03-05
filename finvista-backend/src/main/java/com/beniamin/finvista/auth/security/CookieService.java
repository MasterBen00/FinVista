package com.beniamin.finvista.auth.security;

import com.beniamin.finvista.config.SecurityProperties;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
public class CookieService {
	public static final String ACCESS_TOKEN_COOKIE = "finvista_access_token";
	public static final String REFRESH_TOKEN_COOKIE = "finvista_refresh_token";
	private final SecurityProperties securityProperties;

	public CookieService(SecurityProperties securityProperties) {
		this.securityProperties = securityProperties;
	}

	public void writeAccessCookie(HttpHeaders headers, String token, Duration maxAge) {
		headers.add(HttpHeaders.SET_COOKIE, buildCookie(ACCESS_TOKEN_COOKIE, token, maxAge).toString());
	}

	public void writeRefreshCookie(HttpHeaders headers, String token, Duration maxAge) {
		headers.add(HttpHeaders.SET_COOKIE, buildCookie(REFRESH_TOKEN_COOKIE, token, maxAge).toString());
	}

	public void clearCookies(HttpHeaders headers) {
		headers.add(HttpHeaders.SET_COOKIE, buildCookie(ACCESS_TOKEN_COOKIE, "", Duration.ZERO).toString());
		headers.add(HttpHeaders.SET_COOKIE, buildCookie(REFRESH_TOKEN_COOKIE, "", Duration.ZERO).toString());
	}

	private ResponseCookie buildCookie(String name, String value, Duration maxAge) {
		return ResponseCookie.from(name, value)
			.httpOnly(true)
			.secure(securityProperties.jwt().cookieSecure())
			.sameSite("Lax")
			.path("/")
			.maxAge(maxAge)
			.build();
	}
}
