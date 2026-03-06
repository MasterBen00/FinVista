package com.beniamin.finvista.billing.dto;

import java.math.BigDecimal;
import java.util.List;

public record PricingPlanResponse(
	String plan,
	BigDecimal monthlyPrice,
	String currency,
	List<String> highlights
) {
}
