package com.beniamin.finvista.recurring.dto;

import com.beniamin.finvista.recurring.RecurringFrequency;
import com.beniamin.finvista.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RecurringResponse(
	UUID id,
	TransactionType type,
	BigDecimal amount,
	String currency,
	String category,
	String description,
	String notes,
	UUID accountId,
	UUID toAccountId,
	RecurringFrequency frequency,
	LocalDate nextRunDate,
	boolean active,
	Instant lastRunAt,
	Instant createdAt,
	Instant updatedAt
) {
}
