package com.beniamin.finvista.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
	String provider,
	String failoverOrder,
	String webhookSecret,
	String from,
	int retries,
	int retryBackoffMs,
	String resetLinkBase,
	Resend resend,
	Sendgrid sendgrid
) {
	public record Resend(
		String baseUrl,
		String apiKey
	) {
	}

	public record Sendgrid(
		String baseUrl,
		String apiKey
	) {
	}
}
