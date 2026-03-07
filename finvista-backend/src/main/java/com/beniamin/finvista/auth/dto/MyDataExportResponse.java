package com.beniamin.finvista.auth.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MyDataExportResponse(
	Instant exportedAt,
	Profile profile,
	List<TransactionItem> transactions,
	List<CategoryItem> categories,
	List<AccountItem> accounts,
	List<BudgetItem> budgets,
	List<SavingsGoalItem> savingsGoals,
	List<RecurringItem> recurringTransactions,
	List<ReportScheduleItem> reportSchedules
) {
	public record Profile(
		UUID id,
		String email,
		String fullName,
		String defaultCurrency,
		String language,
		String plan,
		String role,
		Instant createdAt
	) {
	}

	public record TransactionItem(
		UUID id,
		String type,
		BigDecimal amount,
		String currency,
		String category,
		String description,
		String notes,
		String fromAccount,
		String toAccount,
		LocalDate transactionDate,
		Instant createdAt
	) {
	}

	public record CategoryItem(
		UUID id,
		String name,
		String type,
		String color,
		String icon,
		Instant createdAt
	) {
	}

	public record AccountItem(
		UUID id,
		String name,
		String type,
		String currency,
		BigDecimal openingBalance,
		boolean isDefault,
		Instant createdAt
	) {
	}

	public record BudgetItem(
		UUID id,
		String category,
		Integer year,
		Integer month,
		BigDecimal amount,
		String currency,
		Integer alertThresholdPercent,
		Instant createdAt
	) {
	}

	public record SavingsGoalItem(
		UUID id,
		String name,
		BigDecimal targetAmount,
		BigDecimal currentAmount,
		String currency,
		LocalDate targetDate,
		String status,
		Instant createdAt
	) {
	}

	public record RecurringItem(
		UUID id,
		String type,
		BigDecimal amount,
		String currency,
		String category,
		String description,
		String frequency,
		LocalDate nextRunDate,
		boolean active,
		Instant createdAt
	) {
	}

	public record ReportScheduleItem(
		UUID id,
		String templateKey,
		String frequency,
		String timezone,
		String emailTo,
		boolean active,
		Instant createdAt
	) {
	}
}
