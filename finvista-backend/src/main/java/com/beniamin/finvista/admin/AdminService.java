package com.beniamin.finvista.admin;

import com.beniamin.finvista.admin.dto.AdminOverviewResponse;
import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.admin.dto.AdminRuntimeConfigResponse;
import com.beniamin.finvista.admin.dto.AdminUser360EventItemResponse;
import com.beniamin.finvista.admin.dto.AdminUser360Response;
import com.beniamin.finvista.admin.dto.AdminSuspendUserRequest;
import com.beniamin.finvista.admin.dto.AdminUpdateUserPlanRequest;
import com.beniamin.finvista.admin.dto.AdminUpdateUserRoleRequest;
import com.beniamin.finvista.admin.dto.AdminUserDetailResponse;
import com.beniamin.finvista.admin.dto.AdminUserItemResponse;
import com.beniamin.finvista.admin.dto.AuditLogItemResponse;
import com.beniamin.finvista.admin.dto.EmailDeliveryItemResponse;
import com.beniamin.finvista.analytics.ProductAnalyticsService;
import com.beniamin.finvista.analytics.dto.AdminAnalyticsOverviewResponse;
import com.beniamin.finvista.audit.AuditLog;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.audit.AuditLogRepository;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.billing.BillingProperties;
import com.beniamin.finvista.email.EmailDelivery;
import com.beniamin.finvista.email.EmailDeliveryRepository;
import com.beniamin.finvista.email.EmailDeliveryStatus;
import com.beniamin.finvista.email.MailProperties;
import com.beniamin.finvista.household.HouseholdRepository;
import com.beniamin.finvista.auth.session.RefreshTokenSession;
import com.beniamin.finvista.auth.session.RefreshTokenSessionRepository;
import com.beniamin.finvista.support.SupportTicketRepository;
import com.beniamin.finvista.support.SupportTicketStatus;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.UserPlan;
import com.beniamin.finvista.user.UserRole;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.common.ExpiringMemoryCacheService;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import com.beniamin.finvista.auth.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {
	private final AppUserRepository appUserRepository;
	private final HouseholdRepository householdRepository;
	private final TransactionRepository transactionRepository;
	private final AuditLogRepository auditLogRepository;
	private final AuditService auditService;
	private final EmailDeliveryRepository emailDeliveryRepository;
	private final SupportTicketRepository supportTicketRepository;
	private final ProductAnalyticsService productAnalyticsService;
	private final RefreshTokenSessionRepository refreshTokenSessionRepository;
	private final BillingProperties billingProperties;
	private final MailProperties mailProperties;
	private final com.beniamin.finvista.config.SecurityProperties securityProperties;
	private final ExpiringMemoryCacheService cacheService;

	@Value("${app.recurring.sync-cron:0 5 0 * * *}")
	private String recurringCron;

	@Value("${app.currency.sync-cron:0 15 0 * * *}")
	private String currencySyncCron;

	@Transactional(readOnly = true)
	public AdminOverviewResponse overview() {
		return cacheService.getOrCompute("admin:overview", java.time.Duration.ofSeconds(20), () -> {
			long totalUsers = appUserRepository.countByDeletedAtIsNull();
			long proUsers = appUserRepository.countByPlanAndDeletedAtIsNull(UserPlan.PRO);
			long freeUsers = Math.max(0, totalUsers - proUsers);
			long households = householdRepository.countBy();
			LocalDate now = LocalDate.now();
			long txMonth = transactionRepository.countByTransactionDateBetween(now.withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth()));
			long failedEmails = emailDeliveryRepository.countByStatus(EmailDeliveryStatus.FAILED);
			long openSupport = supportTicketRepository.countByStatus(SupportTicketStatus.OPEN) + supportTicketRepository.countByStatus(SupportTicketStatus.IN_PROGRESS);
			long overdueSupport = supportTicketRepository.countBySlaDueAtBeforeAndStatusIn(
				Instant.now(),
				List.of(SupportTicketStatus.OPEN, SupportTicketStatus.IN_PROGRESS)
			);
			return new AdminOverviewResponse(totalUsers, proUsers, freeUsers, households, txMonth, failedEmails, openSupport, overdueSupport);
		});
	}

	@Transactional(readOnly = true)
	public AdminUserDetailResponse userDetail(UUID userId) {
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		return toUserDetail(user);
	}

	@Transactional
	public AdminUser360Response user360(Authentication authentication, UUID userId, String purpose) {
		AppUser actor = requireAdminActor(authentication);
		String normalizedPurpose = purpose == null ? "" : purpose.trim();
		if (normalizedPurpose.length() < 10) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Purpose must be at least 10 characters");
		}
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"ADMIN_USER_360_VIEWED",
			"USER",
			user.getId().toString(),
			AuditStatus.SUCCESS,
			"Admin opened user 360",
			Map.of("purpose", normalizedPurpose)
		);
		List<AdminUser360EventItemResponse> recentEvents = auditLogRepository
			.findTop20ByTargetTypeAndTargetIdOrderByCreatedAtDesc("USER", user.getId().toString())
			.stream()
			.map(item -> new AdminUser360EventItemResponse(
				item.getCreatedAt(),
				item.getAction(),
				item.getStatus(),
				item.getMessage()
			))
			.toList();

		long supportCount = supportTicketRepository.countByUser_Id(user.getId());
		long unresolvedSupport = supportTicketRepository.countByUser_IdAndStatusIn(
			user.getId(),
			List.of(SupportTicketStatus.OPEN, SupportTicketStatus.IN_PROGRESS)
		);
		return new AdminUser360Response(
			user.getId(),
			maskEmail(user.getEmail()),
			user.getFullName(),
			user.getPlan(),
			user.getRole(),
			user.getDefaultCurrency(),
			user.getLanguage(),
			user.getTimezone(),
			user.isSuspended(),
			user.getCreatedAt(),
			transactionRepository.countByUser_Id(user.getId()),
			transactionRepository.lastTransactionDate(user.getId()),
			refreshTokenSessionRepository.countByUser_Id(user.getId()),
			refreshTokenSessionRepository.countByUser_IdAndRevokedAtIsNull(user.getId()),
			supportCount,
			unresolvedSupport,
			user.isWeeklySummaryEmailEnabled(),
			user.isNudgeOptIn(),
			recentEvents
		);
	}

	@Transactional
	public AdminUserDetailResponse suspendUser(Authentication authentication, UUID userId, AdminSuspendUserRequest request) {
		AppUser actor = requireAdminActor(authentication);
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		if (user.getRole() == UserRole.ADMIN) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Cannot suspend an admin user");
		}
		user.setSuspended(true);
		user.setSuspendedReason(request.reason().trim());
		user.setSuspendedAt(Instant.now());
		AppUser saved = appUserRepository.save(user);
		revokeAllSessions(saved.getId());
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"ADMIN_USER_SUSPENDED",
			"USER",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Admin suspended user",
			Map.of("reason", saved.getSuspendedReason())
		);
		return toUserDetail(saved);
	}

	@Transactional
	public AdminUserDetailResponse reactivateUser(Authentication authentication, UUID userId) {
		AppUser actor = requireAdminActor(authentication);
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		user.setSuspended(false);
		user.setSuspendedReason(null);
		user.setSuspendedAt(null);
		AppUser saved = appUserRepository.save(user);
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"ADMIN_USER_REACTIVATED",
			"USER",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Admin reactivated user",
			Map.of()
		);
		return toUserDetail(saved);
	}

	@Transactional
	public AdminUserDetailResponse revokeAllSessions(Authentication authentication, UUID userId) {
		AppUser actor = requireAdminActor(authentication);
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		revokeAllSessions(user.getId());
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"ADMIN_REVOKED_USER_SESSIONS",
			"USER",
			user.getId().toString(),
			AuditStatus.SUCCESS,
			"Admin revoked user sessions",
			Map.of()
		);
		return toUserDetail(user);
	}

	@Transactional
	public AdminUserDetailResponse updateUserRole(Authentication authentication, UUID userId, AdminUpdateUserRoleRequest request) {
		AppUser actor = requireAdminActor(authentication);
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		user.setRole(request.role());
		AppUser saved = appUserRepository.save(user);
		if (saved.isSuspended() && saved.getRole() == UserRole.ADMIN) {
			saved.setSuspended(false);
			saved.setSuspendedReason(null);
			saved.setSuspendedAt(null);
			saved = appUserRepository.save(saved);
		}
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"ADMIN_USER_ROLE_UPDATED",
			"USER",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Admin updated user role",
			Map.of("role", saved.getRole().name())
		);
		return toUserDetail(saved);
	}

	@Transactional
	public AdminUserDetailResponse updateUserPlan(Authentication authentication, UUID userId, AdminUpdateUserPlanRequest request) {
		AppUser actor = requireAdminActor(authentication);
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		user.setPlan(request.plan());
		AppUser saved = appUserRepository.save(user);
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"ADMIN_USER_PLAN_UPDATED",
			"USER",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Admin updated user plan",
			Map.of("plan", saved.getPlan().name())
		);
		return toUserDetail(saved);
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<AdminUserItemResponse> users(String search, int page, int size) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<AppUser> result;
		String normalizedSearch = search == null ? "" : search.trim();
		if (normalizedSearch.isBlank()) {
			result = appUserRepository.findByDeletedAtIsNull(pageable);
		} else {
			result = appUserRepository.searchActive(normalizedSearch, pageable);
		}
		return new AdminPageResponse<>(
			result.getContent().stream().map(this::toUserItem).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<AuditLogItemResponse> auditLogs(
		AuditStatus status,
		String action,
		String actorEmail,
		String search,
		LocalDate fromDate,
		LocalDate toDate,
		int page,
		int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<AuditLog> result = auditLogRepository.search(
			status,
			normalize(action),
			normalize(actorEmail),
			normalize(search),
			fromDate == null ? null : fromDate.atStartOfDay().toInstant(ZoneOffset.UTC),
			toDate == null ? null : toDate.plusDays(1).atStartOfDay().minusNanos(1).toInstant(ZoneOffset.UTC),
			pageable
		);
		return new AdminPageResponse<>(
			result.getContent().stream().map(this::toAuditItem).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<EmailDeliveryItemResponse> emailDeliveries(int page, int size) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<EmailDelivery> result = emailDeliveryRepository.findAll(pageable);
		return new AdminPageResponse<>(
			result.getContent().stream().map(this::toEmailItem).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	@Transactional(readOnly = true)
	public AdminRuntimeConfigResponse runtimeConfig() {
		return cacheService.getOrCompute("admin:runtime", java.time.Duration.ofMinutes(2), () -> new AdminRuntimeConfigResponse(
			normalize(billingProperties.provider(), "mock"),
			normalize(billingProperties.currency(), "USD"),
			billingProperties.proMonthlyPrice() == null ? "0" : billingProperties.proMonthlyPrice().toPlainString(),
			normalize(mailProperties.provider(), "console"),
			normalize(mailProperties.failoverOrder(), ""),
			securityProperties.rateLimit().auth().redisEnabled(),
			normalize(securityProperties.rateLimit().auth().redisPrefix(), "finvista:rl:auth"),
			recurringCron,
			currencySyncCron
		));
	}

	@Transactional(readOnly = true)
	public byte[] auditLogsCsv(
		AuditStatus status,
		String action,
		String actorEmail,
		String search,
		LocalDate fromDate,
		LocalDate toDate
	) {
		Pageable pageable = PageRequest.of(0, 2000, Sort.by(Sort.Direction.DESC, "createdAt"));
		List<AuditLog> logs = auditLogRepository.search(
			status,
			normalize(action),
			normalize(actorEmail),
			normalize(search),
			fromDate == null ? null : fromDate.atStartOfDay().toInstant(ZoneOffset.UTC),
			toDate == null ? null : toDate.plusDays(1).atStartOfDay().minusNanos(1).toInstant(ZoneOffset.UTC),
			pageable
		).getContent();
		StringBuilder csv = new StringBuilder();
		csv.append("id,createdAt,actorEmail,action,targetType,targetId,status,message\n");
		for (AuditLog log : logs) {
			csv.append(csvCell(log.getId())).append(',')
				.append(csvCell(log.getCreatedAt())).append(',')
				.append(csvCell(log.getActorEmail())).append(',')
				.append(csvCell(log.getAction())).append(',')
				.append(csvCell(log.getTargetType())).append(',')
				.append(csvCell(log.getTargetId())).append(',')
				.append(csvCell(log.getStatus())).append(',')
				.append(csvCell(log.getMessage()))
				.append('\n');
		}
		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	@Transactional(readOnly = true)
	public AdminAnalyticsOverviewResponse analyticsOverview(LocalDate fromDate, LocalDate toDate) {
		String key = "admin:analytics:%s:%s".formatted(
			fromDate == null ? "null" : fromDate,
			toDate == null ? "null" : toDate
		);
		return cacheService.getOrCompute(key, java.time.Duration.ofSeconds(30), () -> productAnalyticsService.overview(fromDate, toDate));
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<AuditLogItemResponse> user360AccessLogs(String actorEmail, int page, int size) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<AuditLog> result = auditLogRepository.search(
			null,
			"ADMIN_USER_360_VIEWED",
			normalize(actorEmail),
			null,
			null,
			null,
			pageable
		);
		return new AdminPageResponse<>(
			result.getContent().stream().map(this::toAuditItem).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	private int clamp(int size) {
		if (size < 1) {
			return 20;
		}
		return Math.min(size, 100);
	}

	private String normalize(String value, String fallback) {
		if (value == null || value.isBlank()) {
			return fallback;
		}
		return value.trim();
	}

	private String normalize(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	private AdminUserItemResponse toUserItem(AppUser user) {
		return new AdminUserItemResponse(
			user.getId(),
			user.getEmail(),
			user.getFullName(),
			user.getDefaultCurrency(),
			user.getLanguage(),
			user.getPlan(),
			user.getRole(),
			user.isSuspended(),
			user.getCreatedAt()
		);
	}

	private AdminUserDetailResponse toUserDetail(AppUser user) {
		return new AdminUserDetailResponse(
			user.getId(),
			user.getEmail(),
			user.getFullName(),
			user.getDefaultCurrency(),
			user.getLanguage(),
			user.getTimezone(),
			user.getPlan(),
			user.getRole(),
			user.isSuspended(),
			user.getSuspendedReason(),
			user.getSuspendedAt(),
			user.isWeeklySummaryEmailEnabled(),
			user.isNudgeOptIn(),
			transactionRepository.countByUser_Id(user.getId()),
			transactionRepository.lastTransactionDate(user.getId()),
			refreshTokenSessionRepository.countByUser_Id(user.getId()),
			refreshTokenSessionRepository.countByUser_IdAndRevokedAtIsNull(user.getId()),
			user.getCreatedAt()
		);
	}

	private AuditLogItemResponse toAuditItem(AuditLog item) {
		return new AuditLogItemResponse(
			item.getId(),
			item.getActorUserId(),
			item.getActorEmail(),
			item.getAction(),
			item.getTargetType(),
			item.getTargetId(),
			item.getStatus(),
			item.getMessage(),
			item.getMetadataJson(),
			item.getCreatedAt()
		);
	}

	private EmailDeliveryItemResponse toEmailItem(EmailDelivery item) {
		return new EmailDeliveryItemResponse(
			item.getId(),
			item.getUserId(),
			item.getToEmail(),
			item.getTemplateKey(),
			item.getProvider(),
			item.getStatus(),
			item.getProviderMessageId(),
			item.getErrorMessage(),
			item.getAttemptCount(),
			item.getLastAttemptAt(),
			item.getCreatedAt()
		);
	}

	private String csvCell(Object value) {
		if (value == null) {
			return "\"\"";
		}
		String raw = value.toString().replace("\"", "\"\"");
		return "\"" + raw + "\"";
	}

	private String maskEmail(String email) {
		if (email == null || !email.contains("@")) {
			return "***";
		}
		String[] parts = email.split("@", 2);
		String local = parts[0];
		String domain = parts[1];
		if (local.isEmpty()) {
			return "***@" + domain;
		}
		String maskedLocal;
		if (local.length() <= 2) {
			maskedLocal = local.charAt(0) + "*";
		} else {
			maskedLocal = local.substring(0, 2) + "*".repeat(Math.max(2, local.length() - 2));
		}
		return maskedLocal + "@" + domain;
	}

	private AppUser requireAdminActor(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		AppUser actor = appUserRepository.findByIdAndDeletedAtIsNull(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		if (actor.getRole() != UserRole.ADMIN) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Admin role required");
		}
		return actor;
	}

	private void revokeAllSessions(UUID userId) {
		List<RefreshTokenSession> sessions = refreshTokenSessionRepository.findByUser_IdAndRevokedAtIsNull(userId);
		if (sessions.isEmpty()) {
			return;
		}
		Instant revokedAt = Instant.now();
		for (RefreshTokenSession session : sessions) {
			session.setRevokedAt(revokedAt);
		}
		refreshTokenSessionRepository.saveAll(sessions);
	}
}
