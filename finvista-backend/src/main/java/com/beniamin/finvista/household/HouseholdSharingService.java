package com.beniamin.finvista.household;

import com.beniamin.finvista.budget.BudgetPlan;
import com.beniamin.finvista.budget.BudgetPlanRepository;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.household.dto.HouseholdBudgetStatusResponse;
import com.beniamin.finvista.report.ReportService;
import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionMapper;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.transaction.dto.TransactionPageResponse;
import com.beniamin.finvista.user.PlanAccessService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HouseholdSharingService {
	private final HouseholdAccessService householdAccessService;
	private final PlanAccessService planAccessService;
	private final TransactionRepository transactionRepository;
	private final TransactionMapper transactionMapper;
	private final ReportService reportService;
	private final BudgetPlanRepository budgetPlanRepository;

	@Transactional(readOnly = true)
	public TransactionPageResponse sharedTransactions(
		Authentication authentication,
		UUID householdId,
		TransactionType type,
		String category,
		LocalDate dateFrom,
		LocalDate dateTo,
		Integer month,
		Integer year,
		String search,
		int page,
		int size
	) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		householdAccessService.ensureCanViewTransactions(authentication, householdId);
		validateFilters(month, year, page, size);

		List<UUID> memberIds = householdAccessService.memberUserIds(householdId);
		LocalDate effectiveDateFrom = dateFrom;
		LocalDate effectiveDateTo = dateTo;
		if (year != null) {
			LocalDate yearStart = LocalDate.of(year, 1, 1);
			LocalDate yearEnd = LocalDate.of(year, 12, 31);
			effectiveDateFrom = maxDate(effectiveDateFrom, yearStart);
			effectiveDateTo = minDate(effectiveDateTo, yearEnd);
		}
		if (month != null) {
			YearMonth yearMonth = YearMonth.of(year, month);
			LocalDate monthStart = yearMonth.atDay(1);
			LocalDate monthEnd = yearMonth.atEndOfMonth();
			effectiveDateFrom = maxDate(effectiveDateFrom, monthStart);
			effectiveDateTo = minDate(effectiveDateTo, monthEnd);
		}
		if (effectiveDateFrom != null && effectiveDateTo != null && effectiveDateFrom.isAfter(effectiveDateTo)) {
			return new TransactionPageResponse(List.of(), 0, 0, page, size);
		}

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate", "createdAt"));
		Specification<TransactionEntry> spec = byUserIds(memberIds);
		spec = andIfPresent(spec, byType(type));
		spec = andIfPresent(spec, byCategory(emptyToNull(category)));
		spec = andIfPresent(spec, byDateFrom(effectiveDateFrom));
		spec = andIfPresent(spec, byDateTo(effectiveDateTo));
		spec = andIfPresent(spec, bySearch(emptyToNull(search)));

		Page<TransactionEntry> result = transactionRepository.findAll(spec, pageable);
		return new TransactionPageResponse(
			result.getContent().stream().map(transactionMapper::toResponse).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	@Transactional(readOnly = true)
	public ReportSummaryResponse sharedReportSummary(
		Authentication authentication,
		UUID householdId,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		householdAccessService.ensureCanViewReports(authentication, householdId);
		List<UUID> memberIds = householdAccessService.memberUserIds(householdId);
		return reportService.summaryForUsers(authentication, memberIds, fromDate, toDate, month, year);
	}

	@Transactional(readOnly = true)
	public List<HouseholdBudgetStatusResponse> sharedBudgetStatus(
		Authentication authentication,
		UUID householdId,
		Integer month,
		Integer year
	) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		householdAccessService.ensureCanViewBudgets(authentication, householdId);
		YearMonth ym = resolveYearMonth(month, year);
		List<UUID> memberIds = householdAccessService.memberUserIds(householdId);
		List<BudgetPlan> plans = budgetPlanRepository.findByUser_IdInAndYearAndMonthOrderByCategoryAsc(
			memberIds,
			ym.getYear(),
			ym.getMonthValue()
		);

		Map<String, BigDecimal> budgetByCategory = new HashMap<>();
		Map<String, Integer> thresholdByCategory = new HashMap<>();
		for (BudgetPlan plan : plans) {
			String key = plan.getCategory().toLowerCase();
			budgetByCategory.put(key, budgetByCategory.getOrDefault(key, BigDecimal.ZERO).add(plan.getAmount()));
			thresholdByCategory.put(key, Math.min(
				thresholdByCategory.getOrDefault(key, 80),
				plan.getAlertThresholdPercent() == null ? 80 : plan.getAlertThresholdPercent()
			));
		}

		List<TransactionEntry> txs = transactionRepository.findByUser_IdInAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
			memberIds,
			ym.atDay(1),
			ym.atEndOfMonth()
		);
		Map<String, BigDecimal> spentByCategory = new HashMap<>();
		for (TransactionEntry tx : txs) {
			if (tx.getType() != TransactionType.EXPENSE) {
				continue;
			}
			String key = tx.getCategory().toLowerCase();
			spentByCategory.put(key, spentByCategory.getOrDefault(key, BigDecimal.ZERO).add(tx.getAmount()));
		}

		List<String> categories = new ArrayList<>(budgetByCategory.keySet());
		categories.sort(String::compareTo);
		List<HouseholdBudgetStatusResponse> result = new ArrayList<>();
		for (String key : categories) {
			BigDecimal budget = budgetByCategory.getOrDefault(key, BigDecimal.ZERO);
			BigDecimal spent = spentByCategory.getOrDefault(key, BigDecimal.ZERO);
			BigDecimal remaining = budget.subtract(spent);
			double percent = budget.signum() == 0
				? 0
				: spent.multiply(BigDecimal.valueOf(100)).divide(budget, 2, RoundingMode.HALF_UP).doubleValue();
			int threshold = thresholdByCategory.getOrDefault(key, 80);
			result.add(new HouseholdBudgetStatusResponse(
				key,
				budget,
				spent,
				remaining,
				percent,
				percent >= threshold,
				spent.compareTo(budget) > 0
			));
		}
		return result;
	}

	private YearMonth resolveYearMonth(Integer month, Integer year) {
		if (month == null || year == null) {
			LocalDate now = LocalDate.now();
			return YearMonth.of(now.getYear(), now.getMonthValue());
		}
		if (month < 1 || month > 12) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Month must be between 1 and 12");
		}
		if (year < 1970 || year > 2200) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is out of range");
		}
		return YearMonth.of(year, month);
	}

	private void validateFilters(Integer month, Integer year, int page, int size) {
		if (month != null && (month < 1 || month > 12)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Month must be between 1 and 12");
		}
		if (month != null && year == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is required when month is provided");
		}
		if (year != null && (year < 1970 || year > 2200)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is out of range");
		}
		if (page < 0 || size < 1 || size > 100) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid page or size");
		}
	}

	private String emptyToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	private Specification<TransactionEntry> byUserIds(List<UUID> userIds) {
		return (root, query, cb) -> root.get("user").get("id").in(userIds);
	}

	private Specification<TransactionEntry> byType(TransactionType type) {
		if (type == null) {
			return null;
		}
		return (root, query, cb) -> cb.equal(root.get("type"), type);
	}

	private Specification<TransactionEntry> byCategory(String category) {
		if (category == null) {
			return null;
		}
		return (root, query, cb) -> cb.equal(cb.lower(root.get("category")), category.toLowerCase());
	}

	private Specification<TransactionEntry> byDateFrom(LocalDate from) {
		if (from == null) {
			return null;
		}
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("transactionDate"), from);
	}

	private Specification<TransactionEntry> byDateTo(LocalDate to) {
		if (to == null) {
			return null;
		}
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("transactionDate"), to);
	}

	private Specification<TransactionEntry> bySearch(String search) {
		if (search == null) {
			return null;
		}
		String pattern = "%" + search.toLowerCase() + "%";
		return (root, query, cb) -> cb.or(
			cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern),
			cb.like(cb.lower(cb.coalesce(root.get("notes"), "")), pattern)
		);
	}

	private Specification<TransactionEntry> andIfPresent(Specification<TransactionEntry> base, Specification<TransactionEntry> candidate) {
		if (candidate == null) {
			return base;
		}
		return base.and(candidate);
	}

	private LocalDate maxDate(LocalDate left, LocalDate right) {
		if (left == null) {
			return right;
		}
		return left.isAfter(right) ? left : right;
	}

	private LocalDate minDate(LocalDate left, LocalDate right) {
		if (left == null) {
			return right;
		}
		return left.isBefore(right) ? left : right;
	}
}
