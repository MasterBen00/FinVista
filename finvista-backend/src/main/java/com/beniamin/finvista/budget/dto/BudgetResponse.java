package com.beniamin.finvista.budget.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BudgetResponse(
	UUID id,
	String category,
	Integer month,
	Integer year,
	BigDecimal amount,
	String currency,
	Integer alertThresholdPercent,
	Instant createdAt,
	Instant updatedAt
) {
}
