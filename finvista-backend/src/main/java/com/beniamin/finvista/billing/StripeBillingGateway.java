package com.beniamin.finvista.billing;

import com.beniamin.finvista.common.ApiException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class StripeBillingGateway implements BillingProviderGateway {
	@Override
	public boolean supports(String provider) {
		return "stripe".equalsIgnoreCase(provider);
	}

	@Override
	public BillingCheckoutRequest.Result createCheckout(BillingCheckoutRequest request) {
		throw new ApiException(
			HttpStatus.SERVICE_UNAVAILABLE,
			"BILLING_PROVIDER_NOT_CONFIGURED",
			"Stripe checkout is not configured yet. Use mock provider for local development."
		);
	}

	@Override
	public BillingWebhookPayload parseWebhook(String provider, String payload, Map<String, String> headers, String webhookSecret) {
		throw new ApiException(
			HttpStatus.SERVICE_UNAVAILABLE,
			"BILLING_PROVIDER_NOT_CONFIGURED",
			"Stripe webhook parser is not configured yet."
		);
	}
}
