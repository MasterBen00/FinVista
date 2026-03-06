package com.beniamin.finvista.plan;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.plan")
public record PlanPolicyProperties(
	String adminKey,
	PlanDefaults free,
	PlanDefaults pro
) {
	public record PlanDefaults(
		boolean aiInsightsEnabled,
		boolean advancedReportsEnabled,
		boolean familySharingEnabled,
		int aiDailyLimit
	) {
	}
}
