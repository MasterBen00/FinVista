package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.AuthResponse;
import com.beniamin.finvista.auth.dto.LoginRequest;
import com.beniamin.finvista.auth.dto.PasswordResetRequest;
import com.beniamin.finvista.auth.dto.RegisterRequest;
import com.beniamin.finvista.auth.dto.UpdateProfileRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.auth.security.JwtService;
import com.beniamin.finvista.auth.security.JwtService.TokenPayload;
import com.beniamin.finvista.auth.session.RefreshTokenSession;
import com.beniamin.finvista.auth.session.RefreshTokenSessionRepository;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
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
	private final RefreshTokenSessionRepository refreshTokenSessionRepository;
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

	@Transactional
	public AuthSession login(LoginRequest request) {
		AppUser user = appUserRepository.findByEmailIgnoreCase(request.email().trim())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
		}
		return issueSession(user);
	}

	@Transactional
	public AuthSession refresh(String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Refresh token is missing");
		}
		try {
			Claims claims = jwtService.parse(refreshToken);
			if (!jwtService.isRefreshToken(claims)) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			UUID tokenId = jwtService.tokenId(claims);
			UUID userId = jwtService.userId(claims);
			if (tokenId == null) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			RefreshTokenSession session = refreshTokenSessionRepository.findById(tokenId)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token"));
			if (userId == null || !session.getUser().getId().equals(userId)) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			String tokenHash = hashToken(refreshToken);
			if (!session.getTokenHash().equals(tokenHash)) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			if (session.getRevokedAt() != null) {
				handleRefreshTokenReplay(session);
			}
			if (session.getExpiresAt().isBefore(Instant.now())) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Refresh token expired");
			}
			AppUser user = appUserRepository.findById(session.getUser().getId())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token"));
			return issueSession(user, session);
		} catch (JwtException ex) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
		}
	}

	private void handleRefreshTokenReplay(RefreshTokenSession session) {
		revokeAllUserSessions(session.getUser().getId());
		throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Refresh token reuse detected. Please login again.");
	}

	private void revokeAllUserSessions(UUID userId) {
		List<RefreshTokenSession> activeSessions = refreshTokenSessionRepository.findByUser_IdAndRevokedAtIsNull(userId);
		if (activeSessions.isEmpty()) {
			return;
		}
		Instant revokedAt = Instant.now();
		for (RefreshTokenSession activeSession : activeSessions) {
			activeSession.setRevokedAt(revokedAt);
		}
		refreshTokenSessionRepository.saveAll(activeSessions);
	}

	@Transactional(readOnly = true)
	public UserProfileResponse currentUser(Authentication authentication) {
		AppUser user = resolveAuthenticatedUser(authentication);
		return userMapper.toProfileResponse(user);
	}

	@Transactional
	public void revokeRefreshToken(String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			return;
		}
		try {
			Claims claims = jwtService.parse(refreshToken);
			if (!jwtService.isRefreshToken(claims)) {
				return;
			}
			UUID tokenId = jwtService.tokenId(claims);
			if (tokenId == null) {
				return;
			}
			refreshTokenSessionRepository.findByIdAndRevokedAtIsNull(tokenId).ifPresent(session -> {
				session.setRevokedAt(Instant.now());
				refreshTokenSessionRepository.save(session);
			});
		} catch (JwtException ignored) {
			// no-op for invalid or expired token during logout
		}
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
		return issueSession(user, null);
	}

	private AuthSession issueSession(AppUser user, RefreshTokenSession previousSession) {
		TokenPayload access = jwtService.generateAccessToken(user.getId(), user.getEmail());
		UUID refreshTokenId = UUID.randomUUID();
		TokenPayload refresh = jwtService.generateRefreshToken(user.getId(), user.getEmail(), refreshTokenId);
		RefreshTokenSession newSession = new RefreshTokenSession();
		newSession.setId(refreshTokenId);
		newSession.setUser(user);
		newSession.setTokenHash(hashToken(refresh.token()));
		newSession.setExpiresAt(refresh.expiresAt());
		refreshTokenSessionRepository.save(newSession);
		if (previousSession != null) {
			previousSession.setRevokedAt(Instant.now());
			previousSession.setReplacedByTokenId(refreshTokenId);
			refreshTokenSessionRepository.save(previousSession);
		}
		AuthResponse response = new AuthResponse(userMapper.toProfileResponse(user), access.expiresAt());
		return new AuthSession(response, access, refresh);
	}

	private String hashToken(String token) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
			StringBuilder sb = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		} catch (NoSuchAlgorithmException ex) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Failed to hash token");
		}
	}

	public record AuthSession(
		AuthResponse response,
		TokenPayload accessToken,
		TokenPayload refreshToken
	) {
	}
}
