package com.beniamin.finvista.billing;

import com.beniamin.finvista.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MockBillingGateway implements BillingProviderGateway {
	private final ObjectMapper objectMapper;

	@Override
	public boolean supports(String provider) {
		return "mock".equalsIgnoreCase(provider);
	}

	@Override
	public BillingCheckoutRequest.Result createCheckout(BillingCheckoutRequest request) {
		String providerSession = "mock_" + UUID.randomUUID();
		Instant expiresAt = Instant.now().plusSeconds(30 * 60L);
		String checkoutUrl = request.returnBaseUrl() + "?session=" + request.localSessionId() + "&providerSession=" + providerSession;
		return new BillingCheckoutRequest.Result(providerSession, checkoutUrl, expiresAt);
	}

	@Override
	public BillingWebhookPayload parseWebhook(String provider, String payload, Map<String, String> headers, String webhookSecret) {
		if (webhookSecret != null && !webhookSecret.isBlank()) {
			String signature = headers.getOrDefault("x-billing-signature", "");
			if (!webhookSecret.equals(signature)) {
				throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_WEBHOOK_SIGNATURE", "Invalid billing webhook signature");
			}
		}
		try {
			JsonNode root = objectMapper.readTree(payload == null ? "{}" : payload);
			String eventId = normalize(root.path("eventId").asText());
			String eventType = normalize(root.path("eventType").asText());
			String providerSessionId = normalize(root.path("providerSessionId").asText());
			String paymentStatus = normalize(root.path("paymentStatus").asText());
			if (eventId == null || eventType == null || providerSessionId == null || paymentStatus == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid mock billing webhook payload");
			}
			return new BillingWebhookPayload(eventId, eventType, providerSessionId, paymentStatus);
		} catch (ApiException ex) {
			throw ex;
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid billing webhook payload JSON");
		}
	}

	private String normalize(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}
}
