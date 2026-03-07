package com.beniamin.finvista.auth.dto;

import java.time.Instant;
import java.util.UUID;

public record AuthSessionItemResponse(
	UUID id,
	Instant createdAt,
	Instant lastUsedAt,
	Instant expiresAt,
	Instant revokedAt,
	boolean rememberMe,
	String ipAddress,
	String userAgent,
	boolean current
) {
}
