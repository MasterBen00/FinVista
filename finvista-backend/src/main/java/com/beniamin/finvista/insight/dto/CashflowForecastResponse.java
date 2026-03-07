package com.beniamin.finvista.insight.dto;

import java.math.BigDecimal;
import java.util.List;

public record CashflowForecastResponse(
	int daysProjected,
	BigDecimal currentBalance,
	BigDecimal projectedBalance,
	BigDecimal projectedIncome,
	BigDecimal projectedExpense,
	String riskLevel,
	List<String> notes
) {
}
