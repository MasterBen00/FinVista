package com.beniamin.finvista.budget.dto;

import java.math.BigDecimal;

public record BudgetRecommendationResponse(
	String category,
	BigDecimal suggestedAmount,
	String currency,
	String rationale
) {
}
