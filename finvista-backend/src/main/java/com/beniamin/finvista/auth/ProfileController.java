package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.UpdateProfileRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.auth.dto.MyDataExportResponse;
import com.beniamin.finvista.auth.security.CookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
	private final AuthService authService;
	private final CookieService cookieService;

	@PutMapping
	public ResponseEntity<UserProfileResponse> updateProfile(
		Authentication authentication,
		@Valid @RequestBody UpdateProfileRequest request
	) {
		return ResponseEntity.ok(authService.updateProfile(authentication, request));
	}

	@GetMapping("/export")
	public ResponseEntity<MyDataExportResponse> exportMyData(Authentication authentication) {
		return ResponseEntity.ok(authService.exportMyData(authentication));
	}

	@DeleteMapping
	public ResponseEntity<AuthController.MessageResponse> deleteAccount(Authentication authentication, HttpServletRequest request) {
		authService.revokeRefreshToken(extractRefreshTokenFromCookie(request));
		String message = authService.deleteMyAccount(authentication);
		HttpHeaders headers = new HttpHeaders();
		cookieService.clearCookies(headers);
		return ResponseEntity.ok().headers(headers).body(new AuthController.MessageResponse(message));
	}

	private String extractRefreshTokenFromCookie(HttpServletRequest request) {
		if (request.getCookies() == null) {
			return null;
		}
		for (var cookie : request.getCookies()) {
			if (CookieService.REFRESH_TOKEN_COOKIE.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}
		return null;
	}
}
