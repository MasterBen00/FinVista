package com.beniamin.finvista.ops.dto;

public record RetentionStatusResponse(
	int auditLogRetentionDays,
	int webhookRetentionDays,
	int emailDeliveryRetentionDays,
	int passwordResetRetentionDays,
	String backupPolicy
) {
}
