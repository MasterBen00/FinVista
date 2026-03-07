package com.beniamin.finvista.ops;

import com.beniamin.finvista.ops.dto.RetentionStatusResponse;
import com.beniamin.finvista.ops.dto.ClientErrorEventRequest;
import com.beniamin.finvista.ops.dto.OpsReadinessResponse;
import com.beniamin.finvista.audit.AuditLogRepository;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.user.UserRole;
import java.time.Instant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/ops")
@RequiredArgsConstructor
public class OpsController {
	private final OpsProperties opsProperties;
	private final OpsErrorTrackingService opsErrorTrackingService;
	private final OpsAlertService opsAlertService;
	private final AuditLogRepository auditLogRepository;

	@org.springframework.beans.factory.annotation.Value("${app.ops.alerts.enabled:true}")
	private boolean alertsEnabled;

	@org.springframework.beans.factory.annotation.Value("${app.ops.alerts.admin-emails:}")
	private String adminEmails;

	@org.springframework.beans.factory.annotation.Value("${app.ops.alerts.slack-webhook-url:}")
	private String slackWebhookUrl;

	@GetMapping("/retention-status")
	public ResponseEntity<RetentionStatusResponse> status() {
		return ResponseEntity.ok(new RetentionStatusResponse(
			opsProperties.auditLogRetentionDays(),
			opsProperties.webhookRetentionDays(),
			opsProperties.emailDeliveryRetentionDays(),
			opsProperties.passwordResetRetentionDays(),
			opsProperties.backupPolicy()
		));
	}

	@PostMapping("/client-errors")
	public ResponseEntity<Void> clientErrors(
		Authentication authentication,
		@Valid @RequestBody ClientErrorEventRequest request
	) {
		opsErrorTrackingService.trackClientError(authentication, request);
		return ResponseEntity.accepted().build();
	}

	@PostMapping("/alerts/test")
	public ResponseEntity<Void> testAlert(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal) || principal.role() != UserRole.ADMIN) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Admin role required");
		}
		opsAlertService.send(
			"Manual ops alert test",
			"Triggered by " + principal.email()
				+ " | env=" + (opsProperties.environment() == null ? "" : opsProperties.environment())
				+ " | release=" + (opsProperties.release() == null ? "" : opsProperties.release())
		);
		return ResponseEntity.accepted().build();
	}

	@GetMapping("/readiness")
	public ResponseEntity<OpsReadinessResponse> readiness(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal) || principal.role() != UserRole.ADMIN) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Admin role required");
		}
		Instant from = Instant.now().minusSeconds(3600);
		Instant to = Instant.now();
		long failures = auditLogRepository.countByActionAndCreatedAtBetween("AUTH_REFRESH_FAILED", from, to);
		long success = auditLogRepository.countByActionAndCreatedAtBetween("AUTH_REFRESH_SUCCESS", from, to);
		return ResponseEntity.ok(new OpsReadinessResponse(
			opsProperties.environment(),
			opsProperties.release(),
			alertsEnabled,
			adminEmails != null && !adminEmails.isBlank(),
			slackWebhookUrl != null && !slackWebhookUrl.isBlank(),
			failures,
			success
		));
	}
}
