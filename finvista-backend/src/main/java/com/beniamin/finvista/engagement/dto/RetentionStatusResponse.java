package com.beniamin.finvista.engagement.dto;

import java.time.LocalDate;

public record RetentionStatusResponse(
	LocalDate lastTransactionDate,
	int daysSinceLastTransaction,
	String risk,
	String messageEn,
	String messageBn
) {
}
