package com.beniamin.finvista.ops;

import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class OpsAlertService {
	private final EmailService emailService;
	private final RestClient restClient = RestClient.create();

	@Value("${app.ops.alerts.enabled:true}")
	private boolean alertsEnabled;

	@Value("${app.ops.alerts.admin-emails:}")
	private String adminEmails;

	@Value("${app.ops.alerts.slack-webhook-url:}")
	private String slackWebhookUrl;

	public void send(String title, String body) {
		if (!alertsEnabled) {
			return;
		}
		sendEmail(title, body);
		sendSlack(title, body);
	}

	private void sendEmail(String title, String body) {
		List<String> recipients = Arrays.stream(adminEmails.split(","))
			.map(String::trim)
			.filter(item -> !item.isBlank())
			.toList();
		for (String recipient : recipients) {
			try {
				emailService.send(new EmailSendRequest(
					null,
					recipient.toLowerCase(Locale.ROOT),
					"[FinVista Ops] " + title,
					body,
					null,
					"ops_alert",
					"en"
				));
			} catch (Exception ex) {
				log.warn("Ops email alert failed for {}: {}", recipient, ex.getMessage());
			}
		}
	}

	private void sendSlack(String title, String body) {
		if (slackWebhookUrl == null || slackWebhookUrl.isBlank()) {
			return;
		}
		try {
			restClient.post()
				.uri(slackWebhookUrl)
				.body(java.util.Map.of("text", "*" + title + "*\n" + body))
				.retrieve()
				.toBodilessEntity();
		} catch (Exception ex) {
			log.warn("Ops slack alert failed: {}", ex.getMessage());
		}
	}
}
