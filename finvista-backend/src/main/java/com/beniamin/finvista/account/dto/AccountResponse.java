package com.beniamin.finvista.account.dto;

import com.beniamin.finvista.account.AccountType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
	UUID id,
	String name,
	AccountType type,
	String currency,
	BigDecimal openingBalance,
	BigDecimal currentBalance,
	boolean isDefault,
	Instant createdAt,
	Instant updatedAt
) {
}
