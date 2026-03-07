package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.AuthResponse;
import com.beniamin.finvista.auth.dto.LoginRequest;
import com.beniamin.finvista.auth.dto.PasswordResetConfirmRequest;
import com.beniamin.finvista.auth.dto.PasswordResetRequest;
import com.beniamin.finvista.auth.dto.RegisterRequest;
import com.beniamin.finvista.auth.dto.UpdateProfileRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.auth.password.PasswordResetToken;
import com.beniamin.finvista.auth.password.PasswordResetTokenRepository;
import com.beniamin.finvista.auth.security.JwtService;
import com.beniamin.finvista.auth.security.JwtService.TokenPayload;
import com.beniamin.finvista.auth.session.RefreshTokenSession;
import com.beniamin.finvista.auth.session.RefreshTokenSessionRepository;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.EmailTemplateService;
import com.beniamin.finvista.email.MailProperties;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import com.beniamin.finvista.config.SecurityProperties;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
	private final PasswordResetTokenRepository passwordResetTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final UserMapper userMapper;
	private final EmailService emailService;
	private final EmailTemplateService emailTemplateService;
	private final MailProperties mailProperties;
	private final AuditService auditService;
	private final SecurityProperties securityProperties;
	private final SecureRandom secureRandom = new SecureRandom();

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
		user.setReferralCode(generateReferralCode());
		if (request.referralCode() != null && !request.referralCode().isBlank()) {
			appUserRepository.findByReferralCode(normalizeReferralCode(request.referralCode())).ifPresent(user::setReferredByUser);
		}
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
		return issueSession(user, Boolean.TRUE.equals(request.rememberMe()));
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
			return issueSession(user, session, session.isRememberMe());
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
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		AppUser user = appUserRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
		if (user == null) {
			return "If the email exists, a password reset link has been sent.";
		}
		invalidateActiveResetTokens(user.getId());
		String rawToken = generateResetToken();
		PasswordResetToken token = new PasswordResetToken();
		token.setUser(user);
		token.setTokenHash(hashToken(rawToken));
		token.setExpiresAt(Instant.now().plusSeconds(30 * 60));
		passwordResetTokenRepository.save(token);

		String resetUrl = buildResetUrl(rawToken);
		String subject = emailTemplateService.passwordResetSubject(user.getLanguage());
		String body = emailTemplateService.passwordResetText(user.getFullName(), resetUrl, user.getLanguage());
		String htmlBody = emailTemplateService.passwordResetHtml(user.getFullName(), resetUrl, user.getLanguage());
		emailService.send(new EmailSendRequest(
			user.getId(),
			user.getEmail(),
			subject,
			body,
			htmlBody,
			"password_reset",
			user.getLanguage()
		));
		auditService.log(
			user.getId(),
			user.getEmail(),
			"PASSWORD_RESET_REQUESTED",
			"USER",
			user.getId().toString(),
			AuditStatus.SUCCESS,
			"Password reset requested",
			Map.of()
		);

		return "If the email exists, a password reset link has been sent.";
	}

	@Transactional
	public String confirmPasswordReset(PasswordResetConfirmRequest request) {
		String tokenHash = hashToken(request.token().trim());
		PasswordResetToken token = passwordResetTokenRepository
			.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(tokenHash, Instant.now())
			.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN", "Reset token is invalid or expired"));
		AppUser user = token.getUser();
		user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		appUserRepository.save(user);
		token.setUsedAt(Instant.now());
		passwordResetTokenRepository.save(token);
		invalidateActiveResetTokens(user.getId());
		auditService.log(
			user.getId(),
			user.getEmail(),
			"PASSWORD_RESET_CONFIRMED",
			"USER",
			user.getId().toString(),
			AuditStatus.SUCCESS,
			"Password reset completed",
			Map.of()
		);
		return "Password reset successful. You can now login with your new password.";
	}

	private AppUser resolveAuthenticatedUser(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private AuthSession issueSession(AppUser user) {
		return issueSession(user, false);
	}

	private AuthSession issueSession(AppUser user, boolean rememberMe) {
		return issueSession(user, null, rememberMe);
	}

	private AuthSession issueSession(AppUser user, RefreshTokenSession previousSession, boolean rememberMe) {
		TokenPayload access = jwtService.generateAccessToken(user.getId(), user.getEmail());
		UUID refreshTokenId = UUID.randomUUID();
		int refreshDays = rememberMe
			? securityProperties.jwt().rememberMeRefreshTokenDays()
			: securityProperties.jwt().refreshTokenDays();
		TokenPayload refresh = jwtService.generateRefreshToken(user.getId(), user.getEmail(), refreshTokenId, refreshDays);
		RefreshTokenSession newSession = new RefreshTokenSession();
		newSession.setId(refreshTokenId);
		newSession.setUser(user);
		newSession.setTokenHash(hashToken(refresh.token()));
		newSession.setExpiresAt(refresh.expiresAt());
		newSession.setRememberMe(rememberMe);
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

	private void invalidateActiveResetTokens(UUID userId) {
		List<PasswordResetToken> active = passwordResetTokenRepository.findByUser_IdAndUsedAtIsNull(userId);
		if (active.isEmpty()) {
			return;
		}
		Instant now = Instant.now();
		for (PasswordResetToken item : active) {
			item.setUsedAt(now);
		}
		passwordResetTokenRepository.saveAll(active);
	}

	private String generateResetToken() {
		byte[] bytes = new byte[32];
		secureRandom.nextBytes(bytes);
		return Encoders.BASE64URL.encode(bytes);
	}

	private String buildResetUrl(String token) {
		String base = mailProperties.resetLinkBase();
		if (base == null || base.isBlank()) {
			return "http://localhost:3000/reset-password?token=" + token;
		}
		if (base.contains("{token}")) {
			return base.replace("{token}", token);
		}
		return base + token;
	}

	private String normalizeReferralCode(String value) {
		return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
	}

	private String generateReferralCode() {
		for (int i = 0; i < 12; i++) {
			String candidate = randomCode(8);
			if (!appUserRepository.existsByReferralCode(candidate)) {
				return candidate;
			}
		}
		return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
	}

	private String randomCode(int length) {
		String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
		StringBuilder builder = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			builder.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
		}
		return builder.toString();
	}

	public record AuthSession(
		AuthResponse response,
		TokenPayload accessToken,
		TokenPayload refreshToken
	) {
	}
}
