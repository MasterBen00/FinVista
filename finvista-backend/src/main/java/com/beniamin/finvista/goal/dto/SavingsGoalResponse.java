package com.beniamin.finvista.goal.dto;

import com.beniamin.finvista.goal.SavingsGoalStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record SavingsGoalResponse(
	UUID id,
	String name,
	BigDecimal targetAmount,
	BigDecimal currentAmount,
	String currency,
	LocalDate targetDate,
	SavingsGoalStatus status,
	double progressPercent,
	Instant createdAt,
	Instant updatedAt
) {
}
