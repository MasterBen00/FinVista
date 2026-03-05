package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.AuthResponse;
import com.beniamin.finvista.auth.dto.LoginRequest;
import com.beniamin.finvista.auth.dto.PasswordResetRequest;
import com.beniamin.finvista.auth.dto.RegisterRequest;
import com.beniamin.finvista.auth.dto.UpdateProfileRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.auth.security.JwtService;
import com.beniamin.finvista.auth.security.JwtService.TokenPayload;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
	private final AppUserRepository appUserRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final UserMapper userMapper;

	@Transactional
	public AuthSession register(RegisterRequest request) {
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		if (appUserRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Email is already registered");
		}

		AppUser user = new AppUser();
		user.setEmail(normalizedEmail);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setFullName(request.fullName().trim());
		user = appUserRepository.save(user);
		return issueSession(user);
	}

	@Transactional(readOnly = true)
	public AuthSession login(LoginRequest request) {
		AppUser user = appUserRepository.findByEmailIgnoreCase(request.email().trim())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
		}
		return issueSession(user);
	}

	@Transactional(readOnly = true)
	public AuthSession refresh(String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Refresh token is missing");
		}
		try {
			Claims claims = jwtService.parse(refreshToken);
			if (!jwtService.isRefreshToken(claims)) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			AppUser user = appUserRepository.findById(jwtService.userId(claims))
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token"));
			return issueSession(user);
		} catch (JwtException ex) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
		}
	}

	@Transactional(readOnly = true)
	public UserProfileResponse currentUser(Authentication authentication) {
		AppUser user = resolveAuthenticatedUser(authentication);
		return userMapper.toProfileResponse(user);
	}

	@Transactional
	public UserProfileResponse updateProfile(Authentication authentication, UpdateProfileRequest request) {
		AppUser user = resolveAuthenticatedUser(authentication);
		user.setFullName(request.fullName().trim());
		user.setDefaultCurrency(request.defaultCurrency().toUpperCase(Locale.ROOT));
		user.setLanguage(request.language().toLowerCase(Locale.ROOT));
		return userMapper.toProfileResponse(appUserRepository.save(user));
	}

	public String requestPasswordReset(PasswordResetRequest request) {
		return "If the email exists, a password reset link has been sent (stub).";
	}

	private AppUser resolveAuthenticatedUser(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private AuthSession issueSession(AppUser user) {
		TokenPayload access = jwtService.generateAccessToken(user.getId(), user.getEmail());
		TokenPayload refresh = jwtService.generateRefreshToken(user.getId(), user.getEmail());
		AuthResponse response = new AuthResponse(userMapper.toProfileResponse(user), access.expiresAt());
		return new AuthSession(response, access, refresh);
	}

	public record AuthSession(
		AuthResponse response,
		TokenPayload accessToken,
		TokenPayload refreshToken
	) {
	}
}
