package com.beniamin.finvista.billing.dto;

import com.beniamin.finvista.user.UserPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CheckoutSessionResponse(
	UUID id,
	String provider,
	UserPlan requestedPlan,
	BigDecimal amount,
	String currency,
	String checkoutUrl,
	String status,
	Instant expiresAt
) {
}
