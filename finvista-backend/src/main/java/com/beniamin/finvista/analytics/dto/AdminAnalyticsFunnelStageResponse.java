package com.beniamin.finvista.analytics.dto;

import java.math.BigDecimal;

public record AdminAnalyticsFunnelStageResponse(
	String key,
	String label,
	long users,
	BigDecimal conversionFromPreviousPercent
) {
}
