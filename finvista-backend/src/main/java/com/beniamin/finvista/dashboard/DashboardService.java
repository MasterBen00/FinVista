package com.beniamin.finvista.dashboard;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.dashboard.dto.CategoryBreakdownItem;
import com.beniamin.finvista.dashboard.dto.DashboardSummaryResponse;
import com.beniamin.finvista.dashboard.dto.MonthlyTrendItem;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionMapper;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.transaction.dto.TransactionResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {
	private final TransactionRepository transactionRepository;
	private final TransactionMapper transactionMapper;

	@Transactional(readOnly = true)
	public DashboardSummaryResponse summary(Authentication authentication, Integer months) {
		UUID userId = requirePrincipal(authentication).id();
		int effectiveMonths = months == null ? 12 : months;
		if (effectiveMonths < 6 || effectiveMonths > 12) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Months must be between 6 and 12");
		}

		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		LocalDate monthStart = today.withDayOfMonth(1);
		LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());

		BigDecimal currentBalance = safeAmount(transactionRepository.netBalance(userId));
		BigDecimal monthIncome = safeAmount(transactionRepository.incomeInRange(userId, monthStart, monthEnd));
		BigDecimal monthExpense = safeAmount(transactionRepository.expenseInRange(userId, monthStart, monthEnd));
		BigDecimal savingsRate = monthIncome.signum() <= 0
			? BigDecimal.ZERO
			: monthIncome.subtract(monthExpense)
				.multiply(BigDecimal.valueOf(100))
				.divide(monthIncome, 2, RoundingMode.HALF_UP);

		List<TransactionResponse> recent = transactionRepository.findTop15ByUserIdOrderByTransactionDateDescCreatedAtDesc(userId)
			.stream()
			.map(transactionMapper::toResponse)
			.toList();

		List<CategoryBreakdownItem> breakdown = transactionRepository.expenseCategoryBreakdown(userId, monthStart, monthEnd)
			.stream()
			.map(row -> new CategoryBreakdownItem(row.getCategory(), safeAmount(row.getTotal())))
			.toList();

		LocalDate trendStart = YearMonth.from(today).minusMonths(effectiveMonths - 1L).atDay(1);
		List<TransactionEntry> trendTransactions = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateAsc(userId, trendStart, monthEnd);
		Map<YearMonth, Totals> trendByMonth = new HashMap<>();
		for (TransactionEntry entry : trendTransactions) {
			YearMonth ym = YearMonth.from(entry.getTransactionDate());
			Totals totals = trendByMonth.computeIfAbsent(ym, ignored -> new Totals());
			if (entry.getType() == TransactionType.INCOME) {
				totals.income = totals.income.add(entry.getAmount());
			}
			if (entry.getType() == TransactionType.EXPENSE) {
				totals.expense = totals.expense.add(entry.getAmount());
			}
		}
		List<MonthlyTrendItem> trend = new ArrayList<>();
		YearMonth cursor = YearMonth.from(trendStart);
		YearMonth end = YearMonth.from(today);
		while (!cursor.isAfter(end)) {
			Totals totals = trendByMonth.get(cursor);
			String label = cursor.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + cursor.getYear();
			trend.add(new MonthlyTrendItem(
				label,
				totals == null ? BigDecimal.ZERO : totals.income,
				totals == null ? BigDecimal.ZERO : totals.expense
			));
			cursor = cursor.plusMonths(1);
		}

		return new DashboardSummaryResponse(
			currentBalance,
			monthIncome,
			monthExpense,
			savingsRate,
			recent,
			breakdown,
			trend
		);
	}

	private BigDecimal safeAmount(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}

	private static class Totals {
		private BigDecimal income = BigDecimal.ZERO;
		private BigDecimal expense = BigDecimal.ZERO;
	}
}
