package com.beniamin.finvista.engagement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WeeklySummaryResponse(
	LocalDate fromDate,
	LocalDate toDate,
	String summaryCurrency,
	BigDecimal income,
	BigDecimal expense,
	BigDecimal net,
	BigDecimal savingsRate,
	long transactionCount,
	String topExpenseCategory,
	String tipEn,
	String tipBn
) {
}
