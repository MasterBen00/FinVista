package com.beniamin.finvista.engagement.dto;

public record EngagementPreferenceResponse(
	String timezone,
	boolean weeklySummaryEmailEnabled,
	boolean nudgeOptIn
) {
}
