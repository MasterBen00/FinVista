package com.beniamin.finvista.billing;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.billing")
public record BillingProperties(
	String provider,
	String webhookSecret,
	String returnBaseUrl,
	String currency,
	java.math.BigDecimal proMonthlyPrice,
	boolean allowLegacyDirectUpgrade
) {
}
