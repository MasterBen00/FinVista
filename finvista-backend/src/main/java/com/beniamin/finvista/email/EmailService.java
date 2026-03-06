package com.beniamin.finvista.email;

import com.beniamin.finvista.common.ApiException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(MailProperties.class)
@Slf4j
public class EmailService {
	private final MailProperties mailProperties;
	private final WebClient.Builder webClientBuilder;
	private final org.springframework.beans.factory.ObjectProvider<JavaMailSender> javaMailSenderProvider;

	public void send(String to, String subject, String body) {
		String normalizedTo = normalize(to);
		if (normalizedTo == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Email recipient is required");
		}
		int retries = Math.max(1, mailProperties.retries());
		int backoffMs = Math.max(100, mailProperties.retryBackoffMs());
		for (int attempt = 1; attempt <= retries; attempt++) {
			try {
				dispatch(normalizedTo, subject, body);
				return;
			} catch (Exception ex) {
				log.warn("Email send attempt {} failed for {}", attempt, normalizedTo, ex);
				if (attempt < retries) {
					sleep(backoffMs * attempt);
				}
			}
		}
		throw new ApiException(HttpStatus.BAD_GATEWAY, "EMAIL_DELIVERY_FAILED", "Email delivery failed after retries");
	}

	private void dispatch(String to, String subject, String body) {
		String provider = normalizeProvider(mailProperties.provider());
		switch (provider) {
			case "smtp" -> sendViaSmtp(to, subject, body);
			case "resend" -> sendViaResend(to, subject, body);
			case "sendgrid" -> sendViaSendgrid(to, subject, body);
			default -> log.info("EMAIL CONSOLE -> to: {}, subject: {}, body: {}", to, subject, body);
		}
	}

	private void sendViaSmtp(String to, String subject, String body) {
		JavaMailSender sender = javaMailSenderProvider.getIfAvailable();
		if (sender == null) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_PROVIDER_NOT_CONFIGURED", "SMTP mail sender is not configured");
		}
		SimpleMailMessage message = new SimpleMailMessage();
		message.setTo(to);
		message.setFrom(mailProperties.from());
		message.setSubject(subject);
		message.setText(body);
		sender.send(message);
	}

	private void sendViaResend(String to, String subject, String body) {
		MailProperties.Resend resend = mailProperties.resend();
		if (resend == null || isBlank(resend.apiKey()) || isBlank(resend.baseUrl())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_PROVIDER_NOT_CONFIGURED", "Resend provider is not configured");
		}
		webClientBuilder.baseUrl(resend.baseUrl()).build().post()
			.uri("/emails")
			.contentType(MediaType.APPLICATION_JSON)
			.header("Authorization", "Bearer " + resend.apiKey())
			.bodyValue(Map.of(
				"from", mailProperties.from(),
				"to", new String[] { to },
				"subject", safe(subject),
				"text", safe(body)
			))
			.retrieve()
			.toBodilessEntity()
			.block();
	}

	private void sendViaSendgrid(String to, String subject, String body) {
		MailProperties.Sendgrid sendgrid = mailProperties.sendgrid();
		if (sendgrid == null || isBlank(sendgrid.apiKey()) || isBlank(sendgrid.baseUrl())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_PROVIDER_NOT_CONFIGURED", "SendGrid provider is not configured");
		}
		webClientBuilder.baseUrl(sendgrid.baseUrl()).build().post()
			.uri("/v3/mail/send")
			.contentType(MediaType.APPLICATION_JSON)
			.header("Authorization", "Bearer " + sendgrid.apiKey())
			.bodyValue(Map.of(
				"from", Map.of("email", mailProperties.from()),
				"personalizations", new Object[] { Map.of("to", new Object[] { Map.of("email", to) }) },
				"subject", safe(subject),
				"content", new Object[] { Map.of("type", "text/plain", "value", safe(body)) }
			))
			.retrieve()
			.toBodilessEntity()
			.block();
	}

	private String normalize(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	private String safe(String value) {
		return value == null ? "" : value;
	}

	private String normalizeProvider(String provider) {
		String normalized = normalize(provider);
		return normalized == null ? "console" : normalized.toLowerCase();
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Email retry interrupted");
		}
	}
}
