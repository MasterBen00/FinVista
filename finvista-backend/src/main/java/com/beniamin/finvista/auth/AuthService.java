package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.AuthResponse;
import com.beniamin.finvista.auth.dto.AuthSessionItemResponse;
import com.beniamin.finvista.auth.dto.LoginRequest;
import com.beniamin.finvista.auth.dto.MyDataExportResponse;
import com.beniamin.finvista.auth.dto.PasswordResetConfirmRequest;
import com.beniamin.finvista.auth.dto.PasswordResetRequest;
import com.beniamin.finvista.auth.dto.RegisterRequest;
import com.beniamin.finvista.auth.dto.UpdateProfileRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.account.AccountWalletRepository;
import com.beniamin.finvista.auth.password.PasswordResetToken;
import com.beniamin.finvista.auth.password.PasswordResetTokenRepository;
import com.beniamin.finvista.auth.security.JwtService;
import com.beniamin.finvista.auth.security.JwtService.TokenPayload;
import com.beniamin.finvista.budget.BudgetPlanRepository;
import com.beniamin.finvista.category.CategoryRepository;
import com.beniamin.finvista.auth.session.RefreshTokenSession;
import com.beniamin.finvista.auth.session.RefreshTokenSessionRepository;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.common.SummaryCacheInvalidationService;
import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.EmailTemplateService;
import com.beniamin.finvista.email.MailProperties;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import com.beniamin.finvista.config.SecurityProperties;
import com.beniamin.finvista.goal.SavingsGoalRepository;
import com.beniamin.finvista.recurring.RecurringTransactionRepository;
import com.beniamin.finvista.report.ReportScheduleRepository;
import com.beniamin.finvista.transaction.TransactionRepository;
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
import java.util.Comparator;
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
	private final TransactionRepository transactionRepository;
	private final CategoryRepository categoryRepository;
	private final BudgetPlanRepository budgetPlanRepository;
	private final SavingsGoalRepository savingsGoalRepository;
	private final RecurringTransactionRepository recurringTransactionRepository;
	private final AccountWalletRepository accountWalletRepository;
	private final ReportScheduleRepository reportScheduleRepository;
	private final EmailService emailService;
	private final EmailTemplateService emailTemplateService;
	private final MailProperties mailProperties;
	private final AuditService auditService;
	private final SecurityProperties securityProperties;
	private final SummaryCacheInvalidationService summaryCacheInvalidationService;
	private final SecureRandom secureRandom = new SecureRandom();

	@Transactional
	public AuthSession register(RegisterRequest request, SessionContext sessionContext) {
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		if (appUserRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)) {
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
		return issueSession(user, false, sessionContext);
	}

	@Transactional
	public AuthSession login(LoginRequest request, SessionContext sessionContext) {
		AppUser user = appUserRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(request.email().trim())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));
		if (user.isSuspended()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Your account is suspended. Contact support.");
		}
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
		}
		return issueSession(user, Boolean.TRUE.equals(request.rememberMe()), sessionContext);
	}

	@Transactional
	public AuthSession refresh(String refreshToken, SessionContext sessionContext) {
		UUID refreshUserId = null;
		String refreshUserEmail = null;
		if (refreshToken == null || refreshToken.isBlank()) {
			logRefreshFailure(null, null, "INVALID_TOKEN", "Refresh token missing");
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Refresh token is missing");
		}
		try {
			Claims claims = jwtService.parse(refreshToken);
			if (!jwtService.isRefreshToken(claims)) {
				logRefreshFailure(null, null, "INVALID_TOKEN", "Refresh token type mismatch");
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			UUID tokenId = jwtService.tokenId(claims);
			UUID userId = jwtService.userId(claims);
			refreshUserId = userId;
			refreshUserEmail = jwtService.email(claims);
			if (tokenId == null) {
				logRefreshFailure(userId, refreshUserEmail, "INVALID_TOKEN", "Refresh token id missing");
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			RefreshTokenSession session = refreshTokenSessionRepository.findById(tokenId)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token"));
			if (userId == null || !session.getUser().getId().equals(userId)) {
				logRefreshFailure(userId, refreshUserEmail, "INVALID_TOKEN", "Refresh token user mismatch");
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			String tokenHash = hashToken(refreshToken);
			if (!session.getTokenHash().equals(tokenHash)) {
				logRefreshFailure(userId, refreshUserEmail, "INVALID_TOKEN", "Refresh token hash mismatch");
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
			}
			if (session.getRevokedAt() != null) {
				handleRefreshTokenReplay(session);
			}
			if (session.getExpiresAt().isBefore(Instant.now())) {
				logRefreshFailure(userId, refreshUserEmail, "INVALID_TOKEN", "Refresh token expired");
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Refresh token expired");
			}
			AppUser user = appUserRepository.findById(session.getUser().getId())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token"));
			if (user.isSuspended()) {
				revokeAllUserSessions(user.getId());
				logRefreshFailure(user.getId(), user.getEmail(), "ACCOUNT_SUSPENDED", "Suspended account refresh blocked");
				throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Your account is suspended. Contact support.");
			}
			AuthSession issued = issueSession(user, session, session.isRememberMe(), sessionContext);
			auditService.log(
				user.getId(),
				user.getEmail(),
				"AUTH_REFRESH_SUCCESS",
				"SESSION",
				session.getId().toString(),
				AuditStatus.SUCCESS,
				"Refresh token rotated successfully",
				Map.of("rememberMe", session.isRememberMe())
			);
			return issued;
		} catch (JwtException ex) {
			logRefreshFailure(refreshUserId, refreshUserEmail, "INVALID_TOKEN", "Refresh token parsing failed");
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid refresh token");
		}
	}

	private void handleRefreshTokenReplay(RefreshTokenSession session) {
		UUID replacementId = session.getReplacedByTokenId();
		if (replacementId != null) {
			RefreshTokenSession replacement = refreshTokenSessionRepository.findById(replacementId).orElse(null);
			if (replacement != null && replacement.getRevokedAt() == null && replacement.getExpiresAt().isAfter(Instant.now())) {
				logRefreshFailure(
					session.getUser().getId(),
					session.getUser().getEmail(),
					"STALE_REFRESH_TOKEN",
					"Stale refresh token used after rotation"
				);
				throw new ApiException(HttpStatus.UNAUTHORIZED, "STALE_REFRESH_TOKEN", "Session was refreshed in another request. Please retry.");
			}
		}
		revokeAllUserSessions(session.getUser().getId());
		logRefreshFailure(session.getUser().getId(), session.getUser().getEmail(), "REFRESH_TOKEN_REUSED", "Refresh token replay detected");
		throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Refresh token reuse detected. Please login again.");
	}

	private void logRefreshFailure(UUID userId, String email, String code, String message) {
		auditService.log(
			userId,
			email,
			"AUTH_REFRESH_FAILED",
			"SESSION",
			userId == null ? null : userId.toString(),
			AuditStatus.FAILED,
			message,
			Map.of("code", code)
		);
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

	@Transactional(readOnly = true)
	public MyDataExportResponse exportMyData(Authentication authentication) {
		AppUser user = resolveAuthenticatedUser(authentication);
		return new MyDataExportResponse(
			Instant.now(),
			new MyDataExportResponse.Profile(
				user.getId(),
				user.getEmail(),
				user.getFullName(),
				user.getDefaultCurrency(),
				user.getLanguage(),
				user.getPlan().name(),
				user.getRole().name(),
				user.getCreatedAt()
			),
			transactionRepository.findByUserIdOrderByTransactionDateDescCreatedAtDesc(user.getId()).stream()
				.limit(2_000)
				.map(item -> new MyDataExportResponse.TransactionItem(
					item.getId(),
					item.getType().name(),
					item.getAmount(),
					item.getCurrency(),
					item.getCategory(),
					item.getDescription(),
					item.getNotes(),
					item.getFromAccount(),
					item.getToAccount(),
					item.getTransactionDate(),
					item.getCreatedAt()
				))
				.toList(),
			categoryRepository.findByUserIdOrUserIsNullOrderByTypeAscNameAsc(user.getId()).stream()
				.filter(item -> item.getUser() != null && user.getId().equals(item.getUser().getId()))
				.map(item -> new MyDataExportResponse.CategoryItem(
					item.getId(),
					item.getName(),
					item.getType().name(),
					item.getColor(),
					item.getIcon(),
					item.getCreatedAt()
				))
				.toList(),
			accountWalletRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
				.map(item -> new MyDataExportResponse.AccountItem(
					item.getId(),
					item.getName(),
					item.getType().name(),
					item.getCurrency(),
					item.getOpeningBalance(),
					item.isDefault(),
					item.getCreatedAt()
				))
				.toList(),
			budgetPlanRepository.findByUser_IdOrderByYearDescMonthDescCategoryAsc(user.getId()).stream()
				.limit(500)
				.map(item -> new MyDataExportResponse.BudgetItem(
					item.getId(),
					item.getCategory(),
					item.getYear(),
					item.getMonth(),
					item.getAmount(),
					item.getCurrency(),
					item.getAlertThresholdPercent(),
					item.getCreatedAt()
				))
				.toList(),
			savingsGoalRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
				.map(item -> new MyDataExportResponse.SavingsGoalItem(
					item.getId(),
					item.getName(),
					item.getTargetAmount(),
					item.getCurrentAmount(),
					item.getCurrency(),
					item.getTargetDate(),
					item.getStatus().name(),
					item.getCreatedAt()
				))
				.toList(),
			recurringTransactionRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
				.map(item -> new MyDataExportResponse.RecurringItem(
					item.getId(),
					item.getType().name(),
					item.getAmount(),
					item.getCurrency(),
					item.getCategory(),
					item.getDescription(),
					item.getFrequency().name(),
					item.getNextRunDate(),
					item.isActive(),
					item.getCreatedAt()
				))
				.toList(),
			reportScheduleRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
				.map(item -> new MyDataExportResponse.ReportScheduleItem(
					item.getId(),
					item.getTemplateKey(),
					item.getFrequency().name(),
					item.getTimezone(),
					item.getEmailTo(),
					item.isActive(),
					item.getCreatedAt()
				))
				.toList()
		);
	}

	@Transactional
	public String deleteMyAccount(Authentication authentication) {
		AppUser user = resolveAuthenticatedUser(authentication);
		if (user.getDeletedAt() != null) {
			return "Account already deleted";
		}
		String previousEmail = user.getEmail();
		Instant now = Instant.now();
		user.setDeletedAt(now);
		user.setEmail("deleted+" + user.getId() + "@finvista.local");
		user.setFullName("Deleted User");
		user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
		user.setReferralCode(null);
		user.setReferredByUser(null);
		user.setReferralRewardCredits(0);
		user.setReferralRewardGranted(false);
		appUserRepository.save(user);

		revokeAllUserSessions(user.getId());
		invalidateActiveResetTokens(user.getId());
		auditService.log(
			user.getId(),
			previousEmail,
			"ACCOUNT_DELETED_SELF",
			"USER",
			user.getId().toString(),
			AuditStatus.SUCCESS,
			"User requested account deletion",
			Map.of()
		);
		return "Account deleted successfully";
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

	@Transactional(readOnly = true)
	public List<AuthSessionItemResponse> listSessions(Authentication authentication, String currentRefreshToken) {
		AppUser user = resolveAuthenticatedUser(authentication);
		UUID currentSessionId = null;
		if (currentRefreshToken != null && !currentRefreshToken.isBlank()) {
			try {
				Claims claims = jwtService.parse(currentRefreshToken);
				if (jwtService.isRefreshToken(claims)) {
					currentSessionId = jwtService.tokenId(claims);
				}
			} catch (Exception ignored) {
				// ignore invalid token in cookie
			}
		}
		final UUID currentId = currentSessionId;
		return refreshTokenSessionRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
			.map(item -> new AuthSessionItemResponse(
				item.getId(),
				item.getCreatedAt(),
				item.getLastUsedAt(),
				item.getExpiresAt(),
				item.getRevokedAt(),
				item.isRememberMe(),
				item.getIpAddress(),
				item.getUserAgent(),
				currentId != null && currentId.equals(item.getId())
			))
			.toList();
	}

	@Transactional
	public void revokeSession(Authentication authentication, UUID sessionId) {
		AppUser user = resolveAuthenticatedUser(authentication);
		RefreshTokenSession session = refreshTokenSessionRepository.findById(sessionId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Session not found"));
		if (!session.getUser().getId().equals(user.getId())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Cannot revoke another user's session");
		}
		if (session.getRevokedAt() == null) {
			session.setRevokedAt(Instant.now());
			refreshTokenSessionRepository.save(session);
		}
	}

	@Transactional
	public UserProfileResponse updateProfile(Authentication authentication, UpdateProfileRequest request) {
		AppUser user = resolveAuthenticatedUser(authentication);
		user.setFullName(request.fullName().trim());
		user.setDefaultCurrency(request.defaultCurrency().toUpperCase(Locale.ROOT));
		user.setLanguage(request.language().toLowerCase(Locale.ROOT));
		AppUser saved = appUserRepository.save(user);
		summaryCacheInvalidationService.evictForUser(saved.getId());
		return userMapper.toProfileResponse(saved);
	}

	public String requestPasswordReset(PasswordResetRequest request) {
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		AppUser user = appUserRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail).orElse(null);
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
		revokeAllUserSessions(user.getId());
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
		AppUser user = appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		if (user.getDeletedAt() != null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		if (user.isSuspended()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Your account is suspended. Contact support.");
		}
		return user;
	}

	private AuthSession issueSession(AppUser user, boolean rememberMe, SessionContext sessionContext) {
		return issueSession(user, null, rememberMe, sessionContext);
	}

	private AuthSession issueSession(
		AppUser user,
		RefreshTokenSession previousSession,
		boolean rememberMe,
		SessionContext sessionContext
	) {
		TokenPayload access = jwtService.generateAccessToken(user.getId(), user.getEmail());
		cleanupExpiredSessions(user.getId());
		enforceMaxActiveSessions(user.getId());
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
		newSession.setIpAddress(normalizeIp(sessionContext == null ? null : sessionContext.ipAddress()));
		newSession.setUserAgent(truncateUserAgent(sessionContext == null ? null : sessionContext.userAgent()));
		refreshTokenSessionRepository.save(newSession);
		if (previousSession != null) {
			previousSession.setRevokedAt(Instant.now());
			previousSession.setReplacedByTokenId(refreshTokenId);
			previousSession.setLastUsedAt(Instant.now());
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

	private void cleanupExpiredSessions(UUID userId) {
		refreshTokenSessionRepository.deleteByUser_IdAndExpiresAtBefore(userId, Instant.now());
	}

	private void enforceMaxActiveSessions(UUID userId) {
		int maxActive = Math.max(1, securityProperties.jwt().maxActiveSessions());
		List<RefreshTokenSession> active = refreshTokenSessionRepository.findByUser_IdAndRevokedAtIsNullOrderByCreatedAtDesc(userId);
		if (active.size() < maxActive) {
			return;
		}
		Instant revokedAt = Instant.now();
		active.stream()
			.sorted(Comparator.comparing(RefreshTokenSession::getCreatedAt).reversed())
			.skip(Math.max(0, maxActive - 1L))
			.forEach(item -> item.setRevokedAt(revokedAt));
		refreshTokenSessionRepository.saveAll(active);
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

	private String normalizeIp(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.length() > 64 ? trimmed.substring(0, 64) : trimmed;
	}

	private String truncateUserAgent(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.length() > 512 ? trimmed.substring(0, 512) : trimmed;
	}

	public record AuthSession(
		AuthResponse response,
		TokenPayload accessToken,
		TokenPayload refreshToken
	) {
	}

	public record SessionContext(String userAgent, String ipAddress) {
	}
}
