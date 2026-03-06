package com.beniamin.finvista.billing;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.billing")
public record BillingProperties(
	boolean upgradeMockEnabled
) {
}
