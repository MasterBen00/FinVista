package com.beniamin.finvista.billing;

public record BillingWebhookPayload(
	String eventId,
	String eventType,
	String providerSessionId,
	String paymentStatus
) {
}
