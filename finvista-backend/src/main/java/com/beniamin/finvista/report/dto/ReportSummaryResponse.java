package com.beniamin.finvista.report.dto;

import com.beniamin.finvista.transaction.dto.TransactionResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportSummaryResponse(
	LocalDate fromDate,
	LocalDate toDate,
	String summaryCurrency,
	BigDecimal totalIncome,
	BigDecimal totalExpense,
	BigDecimal netAmount,
	BigDecimal savingsRate,
	long transactionCount,
	List<ReportTypeTotal> totalsByType,
	List<ReportCategoryTotal> totalsByCategory,
	List<TransactionResponse> transactions
) {
}
