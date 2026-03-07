package com.beniamin.finvista.ops.dto;

public record OpsReadinessResponse(
	String environment,
	String release,
	boolean alertsEnabled,
	boolean adminEmailsConfigured,
	boolean slackWebhookConfigured,
	long authRefreshFailuresLastHour,
	long authRefreshSuccessLastHour
) {
}
