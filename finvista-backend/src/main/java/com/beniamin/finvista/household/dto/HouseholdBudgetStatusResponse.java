package com.beniamin.finvista.household.dto;

import java.math.BigDecimal;

public record HouseholdBudgetStatusResponse(
	String category,
	BigDecimal budgetAmount,
	BigDecimal spentAmount,
	BigDecimal remainingAmount,
	double spentPercent,
	boolean thresholdReached,
	boolean overBudget
) {
}
