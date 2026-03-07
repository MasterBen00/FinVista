package com.beniamin.finvista.config;

import com.beniamin.finvista.ops.OpsProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityStartupValidator {
	private static final String DEFAULT_SECRET = "replace-with-a-64-char-secret-for-local-dev";
	private final SecurityProperties securityProperties;
	private final OpsProperties opsProperties;
	@Value("${app.billing.return-base-url:}")
	private String billingReturnBaseUrl;
	@Value("${app.security.allowed-origins:}")
	private String allowedOrigins;
	@Value("${app.ops.alerts.enabled:true}")
	private boolean alertsEnabled;
	@Value("${app.ops.alerts.admin-emails:}")
	private String alertAdminEmails;
	@Value("${app.ops.alerts.slack-webhook-url:}")
	private String alertSlackWebhookUrl;

	@PostConstruct
	void validate() {
		String env = opsProperties.environment() == null ? "" : opsProperties.environment().trim().toLowerCase();
		boolean productionLike = env.equals("prod") || env.equals("production");
		if (!productionLike) {
			return;
		}
		String jwtSecret = securityProperties.jwt().secret();
		if (jwtSecret == null || jwtSecret.isBlank() || DEFAULT_SECRET.equals(jwtSecret)) {
			throw new IllegalStateException("Production startup blocked: JWT secret is not configured securely.");
		}
		if (jwtSecret.length() < 48) {
			throw new IllegalStateException("Production startup blocked: JWT secret must be at least 48 chars.");
		}
		if (!securityProperties.jwt().cookieSecure()) {
			throw new IllegalStateException("Production startup blocked: app.security.jwt.cookie-secure must be true.");
		}
		if (containsLocalOrWildcardOrigin(allowedOrigins)) {
			throw new IllegalStateException("Production startup blocked: ALLOWED_ORIGINS must not include localhost/127.0.0.1/*.");
		}
		if (billingReturnBaseUrl == null || !billingReturnBaseUrl.startsWith("https://")) {
			throw new IllegalStateException("Production startup blocked: BILLING_RETURN_BASE_URL must start with https://.");
		}
		if (alertsEnabled && (isBlank(alertAdminEmails) && isBlank(alertSlackWebhookUrl))) {
			throw new IllegalStateException("Production startup blocked: configure OPS_ALERT_ADMIN_EMAILS or OPS_ALERT_SLACK_WEBHOOK_URL.");
		}
		log.info("Security production checks passed.");
	}

	private boolean containsLocalOrWildcardOrigin(String csvOrigins) {
		if (csvOrigins == null || csvOrigins.isBlank()) {
			return true;
		}
		String normalized = csvOrigins.toLowerCase();
		return normalized.contains("*") || normalized.contains("localhost") || normalized.contains("127.0.0.1");
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
