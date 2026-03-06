package com.beniamin.finvista.billing;

import com.beniamin.finvista.user.UserPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BillingCheckoutRequest(
	UUID localSessionId,
	UUID userId,
	UserPlan requestedPlan,
	BigDecimal amount,
	String currency,
	String returnBaseUrl
) {
	public record Result(String providerSessionId, String checkoutUrl, Instant expiresAt) {
	}
}
