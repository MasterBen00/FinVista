package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.AuthResponse;
import com.beniamin.finvista.auth.dto.LoginRequest;
import com.beniamin.finvista.auth.dto.PasswordResetConfirmRequest;
import com.beniamin.finvista.auth.dto.PasswordResetRequest;
import com.beniamin.finvista.auth.dto.RegisterRequest;
import com.beniamin.finvista.auth.dto.TokenRefreshRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.auth.security.CookieService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
	private final AuthService authService;
	private final CookieService cookieService;

	@PostMapping("/register")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		return issueSession(authService.register(request));
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		return issueSession(authService.login(request));
	}

	@PostMapping("/refresh")
	public ResponseEntity<AuthResponse> refresh(@RequestBody(required = false) TokenRefreshRequest request, HttpServletRequest servletRequest) {
		String refreshToken = request != null ? request.refreshToken() : null;
		if (refreshToken == null || refreshToken.isBlank()) {
			refreshToken = getRefreshTokenFromCookie(servletRequest);
		}
		return issueSession(authService.refresh(refreshToken));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request) {
		authService.revokeRefreshToken(getRefreshTokenFromCookie(request));
		HttpHeaders headers = new HttpHeaders();
		cookieService.clearCookies(headers);
		return ResponseEntity.noContent().headers(headers).build();
	}

	@GetMapping("/me")
	public ResponseEntity<UserProfileResponse> me(Authentication authentication) {
		return ResponseEntity.ok(authService.currentUser(authentication));
	}

	@GetMapping("/csrf")
	public ResponseEntity<CsrfTokenResponse> csrf(CsrfToken csrfToken) {
		return ResponseEntity.ok(new CsrfTokenResponse(csrfToken.getToken(), csrfToken.getHeaderName()));
	}

	@PostMapping("/password-reset/request")
	public ResponseEntity<MessageResponse> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
		return ResponseEntity.ok(new MessageResponse(authService.requestPasswordReset(request)));
	}

	@PostMapping("/password-reset/confirm")
	public ResponseEntity<MessageResponse> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
		return ResponseEntity.ok(new MessageResponse(authService.confirmPasswordReset(request)));
	}

	private ResponseEntity<AuthResponse> issueSession(AuthService.AuthSession session) {
		HttpHeaders headers = new HttpHeaders();
		cookieService.writeAccessCookie(headers, session.accessToken().token(), Duration.between(java.time.Instant.now(), session.accessToken().expiresAt()));
		cookieService.writeRefreshCookie(headers, session.refreshToken().token(), Duration.between(java.time.Instant.now(), session.refreshToken().expiresAt()));
		return ResponseEntity.ok().headers(headers).body(session.response());
	}

	private String getRefreshTokenFromCookie(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		for (Cookie cookie : cookies) {
			if (CookieService.REFRESH_TOKEN_COOKIE.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}
		return null;
	}

	public record MessageResponse(String message) {
	}

	public record CsrfTokenResponse(String token, String headerName) {
	}
}
