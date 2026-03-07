package com.beniamin.finvista.insight.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record InsightAnomalyResponse(
	UUID transactionId,
	LocalDate transactionDate,
	String category,
	BigDecimal amount,
	String severity,
	String reasonEn,
	String reasonBn
) {
}
