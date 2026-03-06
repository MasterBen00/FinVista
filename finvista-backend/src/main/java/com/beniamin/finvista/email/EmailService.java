package com.beniamin.finvista.email;

import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import com.beniamin.finvista.email.dto.EmailSendResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(MailProperties.class)
@Slf4j
public class EmailService {
	private final MailProperties mailProperties;
	private final WebClient.Builder webClientBuilder;
	private final org.springframework.beans.factory.ObjectProvider<JavaMailSender> javaMailSenderProvider;
	private final EmailDeliveryRepository emailDeliveryRepository;
	private final ObjectMapper objectMapper;

	@Transactional
	public EmailSendResult send(EmailSendRequest request) {
		String normalizedTo = normalize(request.to());
		if (normalizedTo == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Email recipient is required");
		}
		EmailDelivery delivery = new EmailDelivery();
		delivery.setUserId(request.userId());
		delivery.setToEmail(normalizedTo);
		delivery.setTemplateKey(normalize(request.templateKey()) == null ? "generic" : normalize(request.templateKey()));
		delivery.setProvider(normalizedProvider());
		delivery.setStatus(EmailDeliveryStatus.PENDING);
		delivery = emailDeliveryRepository.save(delivery);

		int retries = Math.max(1, mailProperties.retries());
		int backoffMs = Math.max(100, mailProperties.retryBackoffMs());
		List<String> providerOrder = providerOrder();
		String lastError = "";
		for (String provider : providerOrder) {
			for (int attempt = 1; attempt <= retries; attempt++) {
				try {
					delivery.setAttemptCount(delivery.getAttemptCount() + 1);
					delivery.setLastAttemptAt(Instant.now());
					EmailSendResult result = dispatch(provider, normalizedTo, request.subject(), request.textBody(), request.htmlBody());
					delivery.setProvider(provider);
					delivery.setProviderMessageId(result.providerMessageId());
					delivery.setStatus(EmailDeliveryStatus.SENT);
					delivery.setErrorMessage(null);
					emailDeliveryRepository.save(delivery);
					return result;
				} catch (Exception ex) {
					lastError = ex.getMessage();
					delivery.setErrorMessage(lastError);
					emailDeliveryRepository.save(delivery);
					log.warn("Email send attempt {} failed on provider {} for {}", attempt, provider, normalizedTo, ex);
					if (attempt < retries) {
						sleep(backoffMs * attempt);
					}
				}
			}
		}

		delivery.setStatus(EmailDeliveryStatus.FAILED);
		delivery.setErrorMessage(lastError);
		emailDeliveryRepository.save(delivery);
		throw new ApiException(HttpStatus.BAD_GATEWAY, "EMAIL_DELIVERY_FAILED", "Email delivery failed after provider failover and retries");
	}

	@Transactional
	public void markDeliveryStatus(String provider, String providerMessageId, EmailDeliveryStatus status, String errorMessage) {
		if (normalize(providerMessageId) == null) {
			return;
		}
		emailDeliveryRepository.findByProviderAndProviderMessageId(provider.toLowerCase(), providerMessageId)
			.ifPresent(item -> {
				item.setStatus(status);
				item.setErrorMessage(errorMessage);
				emailDeliveryRepository.save(item);
			});
	}

	@Transactional
	public void processWebhook(String provider, String payload, Map<String, String> headers) {
		String secret = normalize(mailProperties.webhookSecret());
		if (secret != null) {
			String incoming = normalize(headers.get("x-email-signature"));
			if (!secret.equals(incoming)) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_WEBHOOK_SIGNATURE", "Invalid email webhook signature");
			}
		}
		try {
			JsonNode root = objectMapper.readTree(payload == null ? "{}" : payload);
			String messageId = normalize(root.path("providerMessageId").asText());
			String event = normalize(root.path("event").asText());
			String error = normalize(root.path("error").asText());
			if (messageId == null || event == null) {
				return;
			}
			EmailDeliveryStatus status = switch (event.toLowerCase()) {
				case "delivered" -> EmailDeliveryStatus.DELIVERED;
				case "bounced" -> EmailDeliveryStatus.BOUNCED;
				case "failed" -> EmailDeliveryStatus.FAILED;
				default -> EmailDeliveryStatus.SENT;
			};
			markDeliveryStatus(provider.toLowerCase(), messageId, status, error);
		} catch (ApiException ex) {
			throw ex;
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid email webhook payload");
		}
	}

	@Transactional
	public long cleanupOlderThanDays(int retentionDays) {
		Instant cutoff = Instant.now().minusSeconds(Math.max(1, retentionDays) * 86_400L);
		return emailDeliveryRepository.deleteByCreatedAtBefore(cutoff);
	}

	public void send(String to, String subject, String body) {
		send(new EmailSendRequest(null, to, subject, body, null, "generic", "en"));
	}

	private EmailSendResult dispatch(String provider, String to, String subject, String textBody, String htmlBody) {
		return switch (provider) {
			case "smtp" -> sendViaSmtp(to, subject, textBody);
			case "resend" -> sendViaResend(to, subject, textBody, htmlBody);
			case "sendgrid" -> sendViaSendgrid(to, subject, textBody, htmlBody);
			default -> {
				log.info("EMAIL CONSOLE -> to: {}, subject: {}, body: {}", to, subject, textBody);
				yield new EmailSendResult("console", null);
			}
		};
	}

	private EmailSendResult sendViaSmtp(String to, String subject, String body) {
		JavaMailSender sender = javaMailSenderProvider.getIfAvailable();
		if (sender == null) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_PROVIDER_NOT_CONFIGURED", "SMTP mail sender is not configured");
		}
		SimpleMailMessage message = new SimpleMailMessage();
		message.setTo(to);
		message.setFrom(mailProperties.from());
		message.setSubject(subject == null ? "" : subject);
		message.setText(body == null ? "" : body);
		sender.send(message);
		return new EmailSendResult("smtp", null);
	}

	private EmailSendResult sendViaResend(String to, String subject, String textBody, String htmlBody) {
		MailProperties.Resend resend = mailProperties.resend();
		if (resend == null || isBlank(resend.apiKey()) || isBlank(resend.baseUrl())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_PROVIDER_NOT_CONFIGURED", "Resend provider is not configured");
		}
		ResponseEntity<Void> response = webClientBuilder.baseUrl(resend.baseUrl()).build().post()
			.uri("/emails")
			.contentType(MediaType.APPLICATION_JSON)
			.header("Authorization", "Bearer " + resend.apiKey())
			.bodyValue(Map.of(
				"from", mailProperties.from(),
				"to", new String[] { to },
				"subject", safe(subject),
				"text", safe(textBody),
				"html", safe(htmlBody)
			))
			.retrieve()
			.toBodilessEntity()
			.block();
		String messageId = response == null ? null : response.getHeaders().getFirst("x-message-id");
		return new EmailSendResult("resend", messageId);
	}

	private EmailSendResult sendViaSendgrid(String to, String subject, String textBody, String htmlBody) {
		MailProperties.Sendgrid sendgrid = mailProperties.sendgrid();
		if (sendgrid == null || isBlank(sendgrid.apiKey()) || isBlank(sendgrid.baseUrl())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_PROVIDER_NOT_CONFIGURED", "SendGrid provider is not configured");
		}
		ResponseEntity<Void> response = webClientBuilder.baseUrl(sendgrid.baseUrl()).build().post()
			.uri("/v3/mail/send")
			.contentType(MediaType.APPLICATION_JSON)
			.header("Authorization", "Bearer " + sendgrid.apiKey())
			.bodyValue(Map.of(
				"from", Map.of("email", mailProperties.from()),
				"personalizations", new Object[] { Map.of("to", new Object[] { Map.of("email", to) }) },
				"subject", safe(subject),
				"content", new Object[] {
					Map.of("type", "text/plain", "value", safe(textBody)),
					Map.of("type", "text/html", "value", safe(htmlBody))
				}
			))
			.retrieve()
			.toBodilessEntity()
			.block();
		HttpHeaders headers = response == null ? HttpHeaders.EMPTY : response.getHeaders();
		return new EmailSendResult("sendgrid", headers.getFirst("x-message-id"));
	}

	private List<String> providerOrder() {
		Set<String> items = new LinkedHashSet<>();
		items.add(normalizedProvider());
		String failover = normalize(mailProperties.failoverOrder());
		if (failover != null) {
			for (String token : failover.split(",")) {
				String normalized = normalize(token);
				if (normalized != null) {
					items.add(normalized.toLowerCase());
				}
			}
		}
		return items.stream().toList();
	}

	private String normalizedProvider() {
		String normalized = normalize(mailProperties.provider());
		return normalized == null ? "console" : normalized.toLowerCase();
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
