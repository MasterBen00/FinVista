package com.beniamin.finvista.transaction.dto;

import com.beniamin.finvista.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
	UUID id,
	TransactionType type,
	BigDecimal amount,
	String currency,
	String category,
	String description,
	String notes,
	String receiptUrl,
	String fromAccount,
	String toAccount,
	UUID accountId,
	UUID toAccountId,
	LocalDate transactionDate,
	Instant createdAt,
	Instant updatedAt
) {
}
