package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.audit.AuditStatus;
import java.time.Instant;
import java.util.UUID;

public record AuditLogItemResponse(
	UUID id,
	UUID actorUserId,
	String actorEmail,
	String action,
	String targetType,
	String targetId,
	AuditStatus status,
	String message,
	String metadataJson,
	Instant createdAt
) {
}
