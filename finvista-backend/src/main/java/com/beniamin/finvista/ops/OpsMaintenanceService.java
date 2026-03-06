package com.beniamin.finvista.ops;

import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.auth.password.PasswordResetTokenRepository;
import com.beniamin.finvista.billing.BillingCheckoutSessionRepository;
import com.beniamin.finvista.billing.BillingWebhookEventRepository;
import com.beniamin.finvista.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(OpsProperties.class)
@Slf4j
public class OpsMaintenanceService {
	private final OpsProperties opsProperties;
	private final AuditService auditService;
	private final BillingWebhookEventRepository webhookEventRepository;
	private final BillingCheckoutSessionRepository checkoutSessionRepository;
	private final EmailService emailService;
	private final PasswordResetTokenRepository passwordResetTokenRepository;

	@Scheduled(cron = "${app.ops.retention-cron:0 40 1 * * *}")
	@Transactional
	public void cleanupRetentionData() {
		long auditDeleted = auditService.cleanupOlderThanDays(opsProperties.auditLogRetentionDays());
		long webhookDeleted = webhookEventRepository.deleteByReceivedAtBefore(
			java.time.Instant.now().minusSeconds(Math.max(1, opsProperties.webhookRetentionDays()) * 86_400L)
		);
		long checkoutDeleted = checkoutSessionRepository.deleteByCreatedAtBefore(
			java.time.Instant.now().minusSeconds(Math.max(1, opsProperties.webhookRetentionDays()) * 86_400L)
		);
		long emailDeleted = emailService.cleanupOlderThanDays(opsProperties.emailDeliveryRetentionDays());
		long resetDeleted = passwordResetTokenRepository.deleteByExpiresAtBefore(
			java.time.Instant.now().minusSeconds(Math.max(1, opsProperties.passwordResetRetentionDays()) * 86_400L)
		);
		log.info(
			"Retention cleanup completed: audit={}, webhook={}, checkout={}, email={}, resetTokens={}",
			auditDeleted,
			webhookDeleted,
			checkoutDeleted,
			emailDeleted,
			resetDeleted
		);
	}
}
