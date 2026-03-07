package com.beniamin.finvista.budget;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.budget.dto.BudgetRequest;
import com.beniamin.finvista.budget.dto.BudgetRecommendationResponse;
import com.beniamin.finvista.budget.dto.BudgetResponse;
import com.beniamin.finvista.budget.dto.BudgetStatusResponse;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.notification.NotificationService;
import com.beniamin.finvista.notification.NotificationType;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BudgetService {
	private final BudgetPlanRepository budgetPlanRepository;
	private final AppUserRepository appUserRepository;
	private final TransactionRepository transactionRepository;
	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public List<BudgetResponse> list(Authentication authentication, Integer month, Integer year) {
		UUID userId = userId(authentication);
		List<BudgetPlan> items = (month != null && year != null)
			? budgetPlanRepository.findByUser_IdAndYearAndMonthOrderByCategoryAsc(userId, year, month)
			: budgetPlanRepository.findByUser_IdOrderByYearDescMonthDescCategoryAsc(userId);
		return items.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<BudgetRecommendationResponse> recommendations(Authentication authentication) {
		UUID userId = userId(authentication);
		YearMonth current = YearMonth.now();
		LocalDate from = current.minusMonths(3).atDay(1);
		LocalDate to = current.minusMonths(1).atEndOfMonth();
		return budgetPlanRepository.recommendFromRecentExpenseHistory(userId, from, to)
			.stream()
			.map(item -> new BudgetRecommendationResponse(
				item.getCategory(),
				item.getSuggestedAmount(),
				item.getCurrency(),
				"Based on your average monthly spend in the last 3 months with a 10% safety buffer."
			))
			.toList();
	}

	@Transactional
	public BudgetResponse create(Authentication authentication, BudgetRequest request) {
		AppUser user = user(authentication);
		BudgetPlan item = new BudgetPlan();
		item.setUser(user);
		apply(item, request);
		return toResponse(budgetPlanRepository.save(item));
	}

	@Transactional
	public BudgetResponse update(Authentication authentication, UUID id, BudgetRequest request) {
		UUID userId = userId(authentication);
		BudgetPlan item = budgetPlanRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BUDGET_NOT_FOUND", "Budget not found"));
		apply(item, request);
		return toResponse(budgetPlanRepository.save(item));
	}

	@Transactional
	public void delete(Authentication authentication, UUID id) {
		UUID userId = userId(authentication);
		BudgetPlan item = budgetPlanRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BUDGET_NOT_FOUND", "Budget not found"));
		budgetPlanRepository.delete(item);
	}

	@Transactional(readOnly = true)
	public List<BudgetStatusResponse> status(Authentication authentication, Integer month, Integer year) {
		UUID userId = userId(authentication);
		YearMonth ym = resolveYearMonth(month, year);
		List<BudgetPlan> plans = budgetPlanRepository.findByUser_IdAndYearAndMonthOrderByCategoryAsc(userId, ym.getYear(), ym.getMonthValue());
		return computeStatuses(userId, ym, plans);
	}

	@Transactional
	public List<BudgetStatusResponse> checkAlerts(Authentication authentication, Integer month, Integer year) {
		UUID userId = userId(authentication);
		YearMonth ym = resolveYearMonth(month, year);
		List<BudgetPlan> plans = budgetPlanRepository.findByUser_IdAndYearAndMonthOrderByCategoryAsc(userId, ym.getYear(), ym.getMonthValue());
		List<BudgetStatusResponse> statuses = computeStatuses(userId, ym, plans);
		for (BudgetStatusResponse status : statuses) {
			if (status.thresholdReached()) {
				notificationService.push(
					userId,
					NotificationType.BUDGET_ALERT,
					"Budget alert: " + status.category(),
					"Spent " + status.spentPercent() + "% of budget for " + status.category()
				);
			}
		}
		return statuses;
	}

	private List<BudgetStatusResponse> computeStatuses(UUID userId, YearMonth ym, List<BudgetPlan> plans) {
		LocalDate from = ym.atDay(1);
		LocalDate to = ym.atEndOfMonth();
		List<TransactionEntry> txs = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(userId, from, to);
		List<BudgetStatusResponse> statuses = new ArrayList<>();
		for (BudgetPlan plan : plans) {
			BigDecimal spent = txs.stream()
				.filter(tx -> tx.getType() == TransactionType.EXPENSE)
				.filter(tx -> tx.getCategory().equalsIgnoreCase(plan.getCategory()))
				.map(TransactionEntry::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
			BigDecimal remaining = plan.getAmount().subtract(spent);
			double percent = plan.getAmount().signum() == 0
				? 0
				: spent.multiply(BigDecimal.valueOf(100)).divide(plan.getAmount(), 2, RoundingMode.HALF_UP).doubleValue();
			statuses.add(new BudgetStatusResponse(
				plan.getId(),
				plan.getCategory(),
				plan.getAmount(),
				spent,
				remaining,
				percent,
				percent >= plan.getAlertThresholdPercent(),
				spent.compareTo(plan.getAmount()) > 0
			));
		}
		return statuses;
	}

	private void apply(BudgetPlan item, BudgetRequest request) {
		item.setCategory(request.category().trim());
		item.setMonth(request.month());
		item.setYear(request.year());
		item.setAmount(request.amount());
		item.setCurrency(request.currency().trim().toUpperCase());
		item.setAlertThresholdPercent(request.alertThresholdPercent());
	}

	private BudgetResponse toResponse(BudgetPlan item) {
		return new BudgetResponse(
			item.getId(),
			item.getCategory(),
			item.getMonth(),
			item.getYear(),
			item.getAmount(),
			item.getCurrency(),
			item.getAlertThresholdPercent(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}

	private YearMonth resolveYearMonth(Integer month, Integer year) {
		if (month == null || year == null) {
			LocalDate now = LocalDate.now();
			return YearMonth.of(now.getYear(), now.getMonthValue());
		}
		return YearMonth.of(year, month);
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}

	private AppUser user(Authentication authentication) {
		UUID userId = userId(authentication);
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}
}
