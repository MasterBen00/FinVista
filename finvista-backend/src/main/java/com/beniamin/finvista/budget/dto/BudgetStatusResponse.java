package com.beniamin.finvista.budget.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BudgetStatusResponse(
	UUID budgetId,
	String category,
	BigDecimal budgetAmount,
	BigDecimal spentAmount,
	BigDecimal remainingAmount,
	double spentPercent,
	boolean thresholdReached,
	boolean exceeded
) {
}
