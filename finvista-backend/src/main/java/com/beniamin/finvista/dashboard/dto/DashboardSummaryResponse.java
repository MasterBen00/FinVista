package com.beniamin.finvista.dashboard.dto;

import com.beniamin.finvista.transaction.dto.TransactionResponse;
import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
	BigDecimal currentBalance,
	BigDecimal monthIncome,
	BigDecimal monthExpense,
	BigDecimal savingsRate,
	List<TransactionResponse> recentTransactions,
	List<CategoryBreakdownItem> categoryBreakdown,
	List<MonthlyTrendItem> monthlyTrend
) {
}
