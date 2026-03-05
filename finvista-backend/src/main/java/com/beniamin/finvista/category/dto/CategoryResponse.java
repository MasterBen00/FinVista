package com.beniamin.finvista.category.dto;

import com.beniamin.finvista.transaction.TransactionType;
import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(
	UUID id,
	String name,
	TransactionType type,
	String color,
	String icon,
	boolean isDefault,
	Instant createdAt,
	Instant updatedAt
) {
}
