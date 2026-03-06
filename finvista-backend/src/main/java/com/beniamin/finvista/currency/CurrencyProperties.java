package com.beniamin.finvista.currency;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.currency")
public record CurrencyProperties(
	boolean enabled,
	String baseUrl,
	String apiKey,
	String baseCurrency,
	String syncCron,
	int timeoutSeconds
) {
}
