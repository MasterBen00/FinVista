package com.beniamin.finvista.ops;

import com.beniamin.finvista.ops.dto.RetentionStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/ops")
@RequiredArgsConstructor
public class OpsController {
	private final OpsProperties opsProperties;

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
}
