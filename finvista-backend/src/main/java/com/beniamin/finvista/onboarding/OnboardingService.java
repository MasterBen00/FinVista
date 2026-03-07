package com.beniamin.finvista.onboarding;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.budget.BudgetPlan;
import com.beniamin.finvista.budget.BudgetPlanRepository;
import com.beniamin.finvista.category.Category;
import com.beniamin.finvista.category.CategoryRepository;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.common.SummaryCacheInvalidationService;
import com.beniamin.finvista.onboarding.dto.CompleteOnboardingRequest;
import com.beniamin.finvista.onboarding.dto.OnboardingBudgetSetupItem;
import com.beniamin.finvista.onboarding.dto.OnboardingCompleteResponse;
import com.beniamin.finvista.onboarding.dto.OnboardingStatusResponse;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OnboardingService {
	private final AppUserRepository appUserRepository;
	private final TransactionRepository transactionRepository;
	private final BudgetPlanRepository budgetPlanRepository;
	private final CategoryRepository categoryRepository;
	private final SummaryCacheInvalidationService summaryCacheInvalidationService;

	@Transactional(readOnly = true)
	public OnboardingStatusResponse status(Authentication authentication) {
		UUID userId = userId(authentication);
		boolean hasTransactions = transactionRepository.existsByUser_Id(userId);
		boolean hasBudgets = budgetPlanRepository.existsByUser_Id(userId);
		boolean hasCustomCategories = categoryRepository.countByUser_Id(userId) > 0;
		AppUser user = loadUser(userId);
		return new OnboardingStatusResponse(
			user.isOnboardingCompleted(),
			hasTransactions,
			hasBudgets,
			hasCustomCategories,
			!hasTransactions
		);
	}

	@Transactional
	public OnboardingCompleteResponse complete(Authentication authentication, CompleteOnboardingRequest request) {
		AppUser user = loadUser(userId(authentication));
		applyProfileBasics(user, request);

		boolean seeded = false;
		if (request.seedSampleData() && !transactionRepository.existsByUser_Id(user.getId())) {
			seedSampleData(user);
			seeded = true;
		}

		int budgetsCreated = createStarterBudgets(user, request.budgets());
		user.setOnboardingCompleted(true);
		user.setOnboardingCompletedAt(Instant.now());
		appUserRepository.save(user);
		summaryCacheInvalidationService.evictForUser(user.getId());
		return new OnboardingCompleteResponse(true, user.getOnboardingCompletedAt(), seeded, budgetsCreated);
	}

	@Transactional
	public OnboardingCompleteResponse seedSample(Authentication authentication) {
		AppUser user = loadUser(userId(authentication));
		if (!transactionRepository.existsByUser_Id(user.getId())) {
			seedSampleData(user);
		}
		if (!user.isOnboardingCompleted()) {
			user.setOnboardingCompleted(true);
			user.setOnboardingCompletedAt(Instant.now());
			appUserRepository.save(user);
		}
		summaryCacheInvalidationService.evictForUser(user.getId());
		return new OnboardingCompleteResponse(true, user.getOnboardingCompletedAt(), true, 0);
	}

	private void applyProfileBasics(AppUser user, CompleteOnboardingRequest request) {
		if (request.fullName() != null && !request.fullName().isBlank()) {
			user.setFullName(request.fullName().trim());
		}
		if (request.defaultCurrency() != null && !request.defaultCurrency().isBlank()) {
			user.setDefaultCurrency(request.defaultCurrency().trim().toUpperCase(Locale.ROOT));
		}
		if (request.language() != null && !request.language().isBlank()) {
			user.setLanguage(request.language().trim().toLowerCase(Locale.ROOT));
		}
	}

	private int createStarterBudgets(AppUser user, List<OnboardingBudgetSetupItem> budgets) {
		if (budgets == null || budgets.isEmpty()) {
			return 0;
		}
		int year = LocalDate.now(ZoneOffset.UTC).getYear();
		int month = LocalDate.now(ZoneOffset.UTC).getMonthValue();
		int created = 0;
		for (OnboardingBudgetSetupItem item : budgets) {
			if (item.type() != TransactionType.EXPENSE) {
				continue;
			}
			ensureCategory(user, item.category(), item.type());
			BudgetPlan plan = budgetPlanRepository
				.findByUser_IdAndYearAndMonthAndCategoryIgnoreCase(user.getId(), year, month, item.category().trim())
				.orElseGet(BudgetPlan::new);
			if (plan.getId() == null) {
				plan.setUser(user);
				created++;
			}
			plan.setCategory(item.category().trim());
			plan.setYear(year);
			plan.setMonth(month);
			plan.setAmount(item.amount().setScale(2, RoundingMode.HALF_UP));
			plan.setCurrency(user.getDefaultCurrency());
			plan.setAlertThresholdPercent(item.alertThresholdPercent() == null ? 80 : item.alertThresholdPercent());
			budgetPlanRepository.save(plan);
		}
		return created;
	}

	private void ensureCategory(AppUser user, String categoryName, TransactionType type) {
		categoryRepository.findByUserIdAndNameIgnoreCaseAndType(user.getId(), categoryName.trim(), type).ifPresentOrElse(
			existing -> {
			},
			() -> {
				Category category = new Category();
				category.setUser(user);
				category.setName(categoryName.trim());
				category.setType(type);
				category.setColor("#0EA5E9");
				category.setIcon("i-lucide-wallet");
				category.setDefaultCategory(false);
				categoryRepository.save(category);
			}
		);
	}

	private void seedSampleData(AppUser user) {
		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		List<TransactionEntry> sample = List.of(
			entry(user, TransactionType.INCOME, "Salary", "Monthly salary", new BigDecimal("62000"), today.minusDays(26)),
			entry(user, TransactionType.INCOME, "Freelance", "Client project payout", new BigDecimal("18000"), today.minusDays(18)),
			entry(user, TransactionType.EXPENSE, "Rent", "Apartment rent", new BigDecimal("18000"), today.minusDays(23)),
			entry(user, TransactionType.EXPENSE, "Food", "Groceries and snacks", new BigDecimal("5200"), today.minusDays(20)),
			entry(user, TransactionType.EXPENSE, "Transport", "Ride sharing and bus", new BigDecimal("1900"), today.minusDays(16)),
			entry(user, TransactionType.EXPENSE, "Utilities", "Internet and electricity", new BigDecimal("3100"), today.minusDays(11)),
			entry(user, TransactionType.EXPENSE, "Health", "Pharmacy and checkup", new BigDecimal("1500"), today.minusDays(8)),
			entry(user, TransactionType.EXPENSE, "Education", "Course subscription", new BigDecimal("2200"), today.minusDays(6)),
			entry(user, TransactionType.EXPENSE, "Entertainment", "Movies and outings", new BigDecimal("1700"), today.minusDays(3))
		);
		transactionRepository.saveAll(sample);
	}

	private TransactionEntry entry(
		AppUser user,
		TransactionType type,
		String category,
		String description,
		BigDecimal amount,
		LocalDate date
	) {
		ensureCategory(user, category, type);
		TransactionEntry tx = new TransactionEntry();
		tx.setUser(user);
		tx.setType(type);
		tx.setCategory(category);
		tx.setDescription(description);
		tx.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
		tx.setCurrency(user.getDefaultCurrency());
		tx.setTransactionDate(date);
		return tx;
	}

	private AppUser loadUser(UUID userId) {
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}
}
