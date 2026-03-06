package com.beniamin.finvista.insight.dto;

import java.time.Instant;
import java.util.List;

public record InsightStatusResponse(
	String configuredProvider,
	String activeProvider,
	List<String> failoverOrder,
	boolean supported,
	boolean healthy,
	String plan,
	Instant lastSuccessAt,
	String lastError,
	int cooldownSeconds,
	int maxRequestsPerWindow,
	int windowSeconds,
	int dailyLimit
) {
}
