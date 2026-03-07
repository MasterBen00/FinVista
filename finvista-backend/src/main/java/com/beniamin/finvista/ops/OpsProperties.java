package com.beniamin.finvista.ops;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ops")
public record OpsProperties(
	String retentionCron,
	int auditLogRetentionDays,
	int webhookRetentionDays,
	int emailDeliveryRetentionDays,
	int passwordResetRetentionDays,
	String backupPolicy,
	String environment,
	String release,
	int clientErrorAlertThreshold,
	int clientErrorAlertWindowMinutes
) {
}
