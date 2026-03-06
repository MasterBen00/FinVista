package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.email.EmailDeliveryStatus;
import java.time.Instant;
import java.util.UUID;

public record EmailDeliveryItemResponse(
	UUID id,
	UUID userId,
	String toEmail,
	String templateKey,
	String provider,
	EmailDeliveryStatus status,
	String providerMessageId,
	String errorMessage,
	int attemptCount,
	Instant lastAttemptAt,
	Instant createdAt
) {
}
