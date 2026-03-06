package com.beniamin.finvista.billing.dto;

import com.beniamin.finvista.user.UserPlan;
import jakarta.validation.constraints.NotNull;

public record CreateCheckoutSessionRequest(
	@NotNull(message = "plan is required")
	UserPlan plan
) {
}
