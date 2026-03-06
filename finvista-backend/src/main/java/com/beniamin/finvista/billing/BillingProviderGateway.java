package com.beniamin.finvista.billing;

import java.util.Map;

public interface BillingProviderGateway {
	boolean supports(String provider);

	BillingCheckoutRequest.Result createCheckout(BillingCheckoutRequest request);

	BillingWebhookPayload parseWebhook(String provider, String payload, Map<String, String> headers, String webhookSecret);
}
