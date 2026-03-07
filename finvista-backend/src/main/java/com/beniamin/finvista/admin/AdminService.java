package com.beniamin.finvista.admin;

import com.beniamin.finvista.admin.dto.AdminOverviewResponse;
import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.admin.dto.AdminRuntimeConfigResponse;
import com.beniamin.finvista.admin.dto.AdminUserItemResponse;
import com.beniamin.finvista.admin.dto.AuditLogItemResponse;
import com.beniamin.finvista.admin.dto.EmailDeliveryItemResponse;
import com.beniamin.finvista.audit.AuditLog;
import com.beniamin.finvista.audit.AuditLogRepository;
import com.beniamin.finvista.billing.BillingProperties;
import com.beniamin.finvista.email.EmailDelivery;
import com.beniamin.finvista.email.EmailDeliveryRepository;
import com.beniamin.finvista.email.EmailDeliveryStatus;
import com.beniamin.finvista.email.MailProperties;
import com.beniamin.finvista.household.HouseholdRepository;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.UserPlan;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {
	private final AppUserRepository appUserRepository;
	private final HouseholdRepository householdRepository;
	private final TransactionRepository transactionRepository;
	private final AuditLogRepository auditLogRepository;
	private final EmailDeliveryRepository emailDeliveryRepository;
	private final BillingProperties billingProperties;
	private final MailProperties mailProperties;
	private final com.beniamin.finvista.config.SecurityProperties securityProperties;

	@Value("${app.recurring.sync-cron:0 5 0 * * *}")
	private String recurringCron;

	@Value("${app.currency.sync-cron:0 15 0 * * *}")
	private String currencySyncCron;

	@Transactional(readOnly = true)
	public AdminOverviewResponse overview() {
		long totalUsers = appUserRepository.countByDeletedAtIsNull();
		long proUsers = appUserRepository.countByPlanAndDeletedAtIsNull(UserPlan.PRO);
		long freeUsers = Math.max(0, totalUsers - proUsers);
		long households = householdRepository.countBy();
		LocalDate now = LocalDate.now();
		long txMonth = transactionRepository.countByTransactionDateBetween(now.withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth()));
		long failedEmails = emailDeliveryRepository.countByStatus(EmailDeliveryStatus.FAILED);
		return new AdminOverviewResponse(totalUsers, proUsers, freeUsers, households, txMonth, failedEmails);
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
	public AdminPageResponse<AuditLogItemResponse> auditLogs(int page, int size) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<AuditLog> result = auditLogRepository.findAll(pageable);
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
		return new AdminRuntimeConfigResponse(
			normalize(billingProperties.provider(), "mock"),
			normalize(billingProperties.currency(), "USD"),
			billingProperties.proMonthlyPrice() == null ? "0" : billingProperties.proMonthlyPrice().toPlainString(),
			normalize(mailProperties.provider(), "console"),
			normalize(mailProperties.failoverOrder(), ""),
			securityProperties.rateLimit().auth().redisEnabled(),
			normalize(securityProperties.rateLimit().auth().redisPrefix(), "finvista:rl:auth"),
			recurringCron,
			currencySyncCron
		);
	}

	@Transactional(readOnly = true)
	public byte[] auditLogsCsv() {
		List<AuditLog> logs = auditLogRepository.findTop2000ByOrderByCreatedAtDesc();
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

	private AdminUserItemResponse toUserItem(AppUser user) {
		return new AdminUserItemResponse(
			user.getId(),
			user.getEmail(),
			user.getFullName(),
			user.getDefaultCurrency(),
			user.getLanguage(),
			user.getPlan(),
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
}
