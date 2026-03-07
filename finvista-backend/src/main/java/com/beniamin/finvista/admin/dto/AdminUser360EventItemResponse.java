package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.audit.AuditStatus;
import java.time.Instant;

public record AdminUser360EventItemResponse(
	Instant createdAt,
	String action,
	AuditStatus status,
	String message
) {
}
