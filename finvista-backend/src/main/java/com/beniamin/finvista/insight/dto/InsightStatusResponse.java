package com.beniamin.finvista.insight.dto;

import java.time.Instant;

public record InsightStatusResponse(
	String provider,
	boolean supported,
	boolean healthy,
	Instant lastSuccessAt,
	String lastError,
	int cooldownSeconds,
	int maxRequestsPerWindow,
	int windowSeconds
) {
}
