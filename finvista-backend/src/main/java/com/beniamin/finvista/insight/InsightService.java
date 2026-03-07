package com.beniamin.finvista.insight;

import com.beniamin.finvista.ai.AiProperties;
import com.beniamin.finvista.ai.AiProviderClient;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.insight.dto.InsightItemResponse;
import com.beniamin.finvista.insight.dto.InsightActionResponse;
import com.beniamin.finvista.insight.dto.CashflowForecastResponse;
import com.beniamin.finvista.insight.dto.InsightAnomalyResponse;
import com.beniamin.finvista.insight.dto.InsightStatusResponse;
import com.beniamin.finvista.plan.PlanPolicyService;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.PlanAccessService;
import com.beniamin.finvista.user.UserPlan;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InsightService {
	private final TransactionRepository transactionRepository;
	private final AppUserRepository appUserRepository;
	private final PlanAccessService planAccessService;
	private final PlanPolicyService planPolicyService;
	private final List<AiProviderClient> aiProviderClients;
	private final AiProperties aiProperties;
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final ConcurrentHashMap<UUID, InsightCounterWindow> userInsightBuckets = new ConcurrentHashMap<>();
	private volatile Instant lastSuccessAt;
	private volatile String lastError;
	private volatile String lastProviderUsed;

	@Transactional(readOnly = true)
	public List<InsightItemResponse> generateInsights(Authentication authentication, Integer days) {
		planAccessService.requirePro(authentication, "ai_insights", "AI insights");
		int effectiveDays = days == null ? 60 : days;
		if (effectiveDays < 30 || effectiveDays > 90) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "days must be between 30 and 90");
		}
		AppUser user = loadUser(authentication);
		UUID userId = user.getId();
		UserPlan plan = effectivePlan(user);
		PlanPolicyService.EffectivePolicy policy = planPolicyService.effectivePolicy(user);
		enforceGuardrails(userId, plan, policy.aiDailyLimit());
		LocalDate toDate = LocalDate.now(ZoneOffset.UTC);
		LocalDate fromDate = toDate.minusDays(effectiveDays - 1L);

		List<TransactionEntry> transactions = transactionRepository
			.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(userId, fromDate, toDate);
		if (transactions.isEmpty()) {
			return List.of(new InsightItemResponse(
				"No Data Yet",
				"Add more transactions to receive personalized insights.",
				"Byaktigoto insight pete aro transaction jog korun.",
				"📊"
			));
		}

		String prompt = buildPrompt(transactions, fromDate, toDate);
		List<String> orderedProviders = resolveProviderOrder();
		String raw = null;
		List<String> errors = new ArrayList<>();
		for (String provider : orderedProviders) {
			AiProviderClient client = aiProviderClients.stream()
				.filter(item -> item.supports(provider))
				.findFirst()
				.orElse(null);
			if (client == null) {
				errors.add(provider + ":unsupported");
				continue;
			}
			try {
				raw = client.generate(prompt);
				lastProviderUsed = provider;
				break;
			} catch (ApiException ex) {
				errors.add(provider + ":" + ex.code());
			} catch (Exception ex) {
				log.warn("AI generation failed on provider {}", provider, ex);
				errors.add(provider + ":runtime_error");
			}
		}

		if (raw == null) {
			String aggregated = errors.isEmpty()
				? "No AI provider available"
				: "All AI providers failed: " + String.join(", ", errors);
			lastError = aggregated;
			throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_GENERATION_FAILED", aggregated);
		}

		List<InsightItemResponse> parsed = parseInsights(raw);
		lastSuccessAt = Instant.now();
		lastError = null;
		if (parsed.isEmpty()) {
			return List.of(new InsightItemResponse(
				"Insight Unavailable",
				"AI response format was invalid. Please refresh to try again.",
				"AI response format thik chhilo na. Abar refresh korun.",
				"⚠️"
			));
		}
		return parsed.size() > 5 ? parsed.subList(0, 5) : parsed;
	}

	@Transactional(readOnly = true)
	public InsightStatusResponse status(Authentication authentication) {
		AppUser user = loadUser(authentication);
		UserPlan plan = effectivePlan(user);
		PlanPolicyService.EffectivePolicy policy = planPolicyService.effectivePolicy(user);
		String configuredProvider = configuredProvider();
		List<String> failoverOrder = resolveProviderOrder();
		boolean supported = aiProviderClients.stream().anyMatch(item -> item.supports(configuredProvider));
		boolean healthy = supported && (lastError == null || lastError.isBlank());
		return new InsightStatusResponse(
			configuredProvider,
			lastProviderUsed == null ? configuredProvider : lastProviderUsed,
			failoverOrder,
			supported,
			healthy,
			plan.name(),
			lastSuccessAt,
			lastError,
			cooldownSeconds(plan),
			maxRequestsPerWindow(plan),
			windowSeconds(plan),
			policy.aiDailyLimit() > 0 ? policy.aiDailyLimit() : dailyLimit(plan)
		);
	}

	@Transactional(readOnly = true)
	public List<InsightActionResponse> actions(Authentication authentication) {
		AppUser user = loadUser(authentication);
		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		LocalDate monthStart = today.withDayOfMonth(1);
		List<TransactionEntry> monthTx = transactionRepository
			.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(user.getId(), monthStart, today);
		List<InsightActionResponse> actions = new ArrayList<>();

		BigDecimal income = monthTx.stream()
			.filter(tx -> tx.getType() == TransactionType.INCOME)
			.map(TransactionEntry::getAmount)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal expense = monthTx.stream()
			.filter(tx -> tx.getType() == TransactionType.EXPENSE)
			.map(TransactionEntry::getAmount)
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		if (income.signum() > 0 && expense.compareTo(income) > 0) {
			actions.add(new InsightActionResponse(
				"Stop negative cashflow this month",
				"Your current expense exceeded income. Set a hard cap on top 2 spending categories for the rest of this month.",
				"E mashe apnar khoroch income er cheye beshi. Top 2 category te baki masher jonne hard cap set korun.",
				"high",
				"/budgets"
			));
		}

		Map<String, BigDecimal> expenseByCategory = new HashMap<>();
		for (TransactionEntry tx : monthTx) {
			if (tx.getType() != TransactionType.EXPENSE) {
				continue;
			}
			expenseByCategory.merge(tx.getCategory(), tx.getAmount(), BigDecimal::add);
		}
		expenseByCategory.entrySet().stream()
			.max(Map.Entry.comparingByValue())
			.ifPresent(top -> actions.add(new InsightActionResponse(
				"Optimize top expense category",
				"Your highest spend category this month is " + top.getKey() + ". Try a 10% reduction target this week.",
				"Ei mashe sobcheye beshi khoroch category " + top.getKey() + ". Ei week e 10% komanor target nin.",
				"medium",
				"/transactions"
			)));

		if (actions.isEmpty()) {
			actions.add(new InsightActionResponse(
				"Keep consistency",
				"Your spending trend looks stable. Keep logging daily so forecasts remain accurate.",
				"Apnar spending trend stable. Forecast accurate rakhte protidin transaction add korun.",
				"low",
				"/dashboard"
			));
		}
		return actions.size() > 5 ? actions.subList(0, 5) : actions;
	}

	@Transactional(readOnly = true)
	public CashflowForecastResponse forecast(Authentication authentication, Integer days) {
		AppUser user = loadUser(authentication);
		int horizon = days == null ? 30 : Math.max(7, Math.min(days, 90));
		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		LocalDate start = today.minusDays(89);
		List<TransactionEntry> txs = transactionRepository
			.findByUserIdAndTransactionDateBetweenOrderByTransactionDateAsc(user.getId(), start, today);

		BigDecimal currentBalance = transactionRepository.netBalance(user.getId());
		BigDecimal totalIncome = txs.stream()
			.filter(tx -> tx.getType() == TransactionType.INCOME)
			.map(TransactionEntry::getAmount)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal totalExpense = txs.stream()
			.filter(tx -> tx.getType() == TransactionType.EXPENSE)
			.map(TransactionEntry::getAmount)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal dayCount = BigDecimal.valueOf(Math.max(1, 90));
		BigDecimal dailyIncome = totalIncome.divide(dayCount, 6, RoundingMode.HALF_UP);
		BigDecimal dailyExpense = totalExpense.divide(dayCount, 6, RoundingMode.HALF_UP);
		BigDecimal projectedIncome = dailyIncome.multiply(BigDecimal.valueOf(horizon)).setScale(2, RoundingMode.HALF_UP);
		BigDecimal projectedExpense = dailyExpense.multiply(BigDecimal.valueOf(horizon)).setScale(2, RoundingMode.HALF_UP);
		BigDecimal projectedBalance = currentBalance.add(projectedIncome).subtract(projectedExpense).setScale(2, RoundingMode.HALF_UP);
		String risk = projectedBalance.signum() < 0 ? "high" : projectedBalance.compareTo(currentBalance) < 0 ? "medium" : "low";
		List<String> notes = List.of(
			"Forecast uses your last 90 days spending pattern.",
			"Adjust recurring bills and savings plans to improve projected balance."
		);
		return new CashflowForecastResponse(
			horizon,
			currentBalance.setScale(2, RoundingMode.HALF_UP),
			projectedBalance,
			projectedIncome,
			projectedExpense,
			risk,
			notes
		);
	}

	@Transactional(readOnly = true)
	public List<InsightAnomalyResponse> anomalies(Authentication authentication) {
		AppUser user = loadUser(authentication);
		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		LocalDate start = today.minusDays(90);
		List<TransactionEntry> txs = transactionRepository
			.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(user.getId(), start, today)
			.stream()
			.filter(tx -> tx.getType() == TransactionType.EXPENSE)
			.toList();
		if (txs.isEmpty()) {
			return List.of();
		}
		Map<String, BigDecimal> avgByCategory = new HashMap<>();
		Map<String, Long> countByCategory = new HashMap<>();
		for (TransactionEntry tx : txs) {
			avgByCategory.merge(tx.getCategory(), tx.getAmount(), BigDecimal::add);
			countByCategory.merge(tx.getCategory(), 1L, Long::sum);
		}
		for (Map.Entry<String, BigDecimal> entry : avgByCategory.entrySet()) {
			long count = countByCategory.getOrDefault(entry.getKey(), 1L);
			entry.setValue(entry.getValue().divide(BigDecimal.valueOf(count), 4, RoundingMode.HALF_UP));
		}
		return txs.stream()
			.filter(tx -> {
				BigDecimal avg = avgByCategory.getOrDefault(tx.getCategory(), tx.getAmount());
				BigDecimal threshold = avg.multiply(BigDecimal.valueOf(2.0));
				return tx.getAmount().compareTo(threshold) > 0;
			})
			.sorted(Comparator.comparing(TransactionEntry::getAmount).reversed())
			.limit(5)
			.map(tx -> {
				BigDecimal avg = avgByCategory.getOrDefault(tx.getCategory(), tx.getAmount());
				return new InsightAnomalyResponse(
					tx.getId(),
					tx.getTransactionDate(),
					tx.getCategory(),
					tx.getAmount(),
					tx.getAmount().compareTo(avg.multiply(BigDecimal.valueOf(3))) > 0 ? "high" : "medium",
					"Expense is much higher than your usual " + tx.getCategory() + " pattern.",
					"Ei khoroch apnar normal " + tx.getCategory() + " pattern er cheye onek beshi."
				);
			})
			.toList();
	}

	private String buildPrompt(List<TransactionEntry> transactions, LocalDate fromDate, LocalDate toDate) {
		BigDecimal income = BigDecimal.ZERO;
		BigDecimal expense = BigDecimal.ZERO;
		Map<String, BigDecimal> byCategory = new HashMap<>();
		for (TransactionEntry tx : transactions) {
			if (tx.getType() == TransactionType.INCOME) {
				income = income.add(tx.getAmount());
			}
			if (tx.getType() == TransactionType.EXPENSE) {
				expense = expense.add(tx.getAmount());
				byCategory.put(tx.getCategory(), byCategory.getOrDefault(tx.getCategory(), BigDecimal.ZERO).add(tx.getAmount()));
			}
		}
		List<Map.Entry<String, BigDecimal>> topCategories = byCategory.entrySet().stream()
			.sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
			.limit(5)
			.toList();

		StringBuilder txSamples = new StringBuilder();
		transactions.stream().limit(40).forEach(tx -> txSamples
			.append(tx.getTransactionDate()).append(" | ")
			.append(tx.getType()).append(" | ")
			.append(tx.getCategory()).append(" | ")
			.append(tx.getAmount()).append(" ").append(tx.getCurrency()).append(" | ")
			.append(tx.getDescription() == null ? "" : tx.getDescription())
			.append("\n"));

		StringBuilder topCats = new StringBuilder();
		for (Map.Entry<String, BigDecimal> entry : topCategories) {
			topCats.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
		}

		return """
			You are a friendly Bangladeshi personal finance coach.
			Analyze the user's transactions and produce practical, specific, non-judgmental guidance.
			Write bilingual insights in English and Bangla.
			Return ONLY valid JSON array (no markdown, no extra text).
			Format exactly:
			[
			  {"title":"...", "text_en":"...", "text_bn":"...", "emoji":"..."}
			]
			Rules:
			- 3 to 5 insights
			- text_en and text_bn should each be concise (max ~220 chars each)
			- include at least one actionable suggestion
			- use realistic emojis only
			- don't mention missing data, just provide the best insights

			Period: %s to %s
			Transactions count: %d
			Total income: %s
			Total expense: %s
			Top expense categories:
			%s
			Sample transactions:
			%s
			""".formatted(
			fromDate,
			toDate,
			transactions.size(),
			income,
			expense,
			topCats,
			txSamples
		);
	}

	private List<InsightItemResponse> parseInsights(String raw) {
		if (raw == null || raw.isBlank()) {
			return List.of();
		}
		String json = extractJsonArray(raw);
		if (json == null) {
			return List.of();
		}
		try {
			List<Map<String, Object>> items = objectMapper.readValue(json, new TypeReference<>() {
			});
			List<InsightItemResponse> results = new ArrayList<>();
			for (Map<String, Object> item : items) {
				String title = normalize(item.get("title"));
				String textEn = normalize(item.get("text_en"));
				String textBn = normalize(item.get("text_bn"));
				String emoji = normalize(item.get("emoji"));
				if (title.isBlank() || textEn.isBlank() || textBn.isBlank()) {
					continue;
				}
				if (emoji.isBlank()) {
					emoji = "💡";
				}
				results.add(new InsightItemResponse(title, textEn, textBn, emoji));
			}
			return results;
		} catch (Exception ex) {
			log.warn("Failed to parse AI insights JSON", ex);
			return List.of();
		}
	}

	private String extractJsonArray(String raw) {
		int start = raw.indexOf('[');
		int end = raw.lastIndexOf(']');
		if (start < 0 || end <= start) {
			return null;
		}
		return raw.substring(start, end + 1);
	}

	private String normalize(Object value) {
		return value == null ? "" : String.valueOf(value).trim();
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}

	private void enforceGuardrails(UUID userId, UserPlan plan, int policyDailyLimit) {
		long now = Instant.now().getEpochSecond();
		long window = windowSeconds(plan);
		int maxRequests = maxRequestsPerWindow(plan);
		int cooldown = cooldownSeconds(plan);
		long dayWindow = 86_400L;
		int maxDailyRequests = policyDailyLimit > 0 ? policyDailyLimit : dailyLimit(plan);
		InsightCounterWindow counterWindow = userInsightBuckets.computeIfAbsent(
			userId,
			ignored -> new InsightCounterWindow(now, new AtomicInteger(0), 0, now, new AtomicInteger(0))
		);

		synchronized (counterWindow) {
			if (counterWindow.lastRequestAt > 0 && now - counterWindow.lastRequestAt < cooldown) {
				long retryIn = cooldown - (now - counterWindow.lastRequestAt);
				throw new ApiException(
					HttpStatus.TOO_MANY_REQUESTS,
					"INSIGHT_COOLDOWN",
					"Please wait " + retryIn + " seconds before requesting new insights."
				);
			}
			if (now - counterWindow.windowStart >= window) {
				counterWindow.windowStart = now;
				counterWindow.counter.set(0);
			}
			if (now - counterWindow.dayStart >= dayWindow) {
				counterWindow.dayStart = now;
				counterWindow.dayCounter.set(0);
			}
			int count = counterWindow.counter.incrementAndGet();
			if (count > maxRequests) {
				throw new ApiException(
					HttpStatus.TOO_MANY_REQUESTS,
					"INSIGHT_RATE_LIMITED",
					"Insight request limit reached. Try again in the next window."
				);
			}
			int dayCount = counterWindow.dayCounter.incrementAndGet();
			if (dayCount > maxDailyRequests) {
				throw new ApiException(
					HttpStatus.TOO_MANY_REQUESTS,
					"INSIGHT_DAILY_LIMIT",
					"Daily insight quota reached for plan " + plan.name() + "."
				);
			}
			counterWindow.lastRequestAt = now;
		}
	}

	private String configuredProvider() {
		return aiProperties.provider() == null ? "groq" : aiProperties.provider().trim().toLowerCase();
	}

	private int cooldownSeconds(UserPlan plan) {
		int planValue = plan == UserPlan.PRO
			? safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().pro() == null ? 0 : aiProperties.guardrail().pro().cooldownSeconds())
			: safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().free() == null ? 0 : aiProperties.guardrail().free().cooldownSeconds());
		if (planValue > 0) {
			return planValue;
		}
		if (aiProperties.guardrail() == null || aiProperties.guardrail().cooldownSeconds() <= 0) {
			return 30;
		}
		return aiProperties.guardrail().cooldownSeconds();
	}

	private int maxRequestsPerWindow(UserPlan plan) {
		int planValue = plan == UserPlan.PRO
			? safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().pro() == null ? 0 : aiProperties.guardrail().pro().maxRequestsPerWindow())
			: safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().free() == null ? 0 : aiProperties.guardrail().free().maxRequestsPerWindow());
		if (planValue > 0) {
			return planValue;
		}
		if (aiProperties.guardrail() == null || aiProperties.guardrail().maxRequestsPerWindow() <= 0) {
			return 8;
		}
		return aiProperties.guardrail().maxRequestsPerWindow();
	}

	private int windowSeconds(UserPlan plan) {
		int planValue = plan == UserPlan.PRO
			? safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().pro() == null ? 0 : aiProperties.guardrail().pro().windowSeconds())
			: safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().free() == null ? 0 : aiProperties.guardrail().free().windowSeconds());
		if (planValue > 0) {
			return planValue;
		}
		if (aiProperties.guardrail() == null || aiProperties.guardrail().windowSeconds() <= 0) {
			return 3600;
		}
		return aiProperties.guardrail().windowSeconds();
	}

	private int dailyLimit(UserPlan plan) {
		int planValue = plan == UserPlan.PRO
			? safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().pro() == null ? 0 : aiProperties.guardrail().pro().dailyLimit())
			: safeValue(aiProperties.guardrail() == null || aiProperties.guardrail().free() == null ? 0 : aiProperties.guardrail().free().dailyLimit());
		if (planValue > 0) {
			return planValue;
		}
		if (aiProperties.guardrail() == null || aiProperties.guardrail().dailyLimit() <= 0) {
			return 25;
		}
		return aiProperties.guardrail().dailyLimit();
	}

	private int safeValue(int value) {
		return Math.max(0, value);
	}

	private List<String> resolveProviderOrder() {
		LinkedHashSet<String> order = new LinkedHashSet<>();
		order.add(configuredProvider());
		if (aiProperties.failoverOrder() != null && !aiProperties.failoverOrder().isBlank()) {
			for (String item : aiProperties.failoverOrder().split(",")) {
				String normalized = item == null ? "" : item.trim().toLowerCase();
				if (!normalized.isBlank()) {
					order.add(normalized);
				}
			}
		}
		if (order.isEmpty()) {
			order.add("groq");
		}
		return order.stream().toList();
	}

	private AppUser loadUser(Authentication authentication) {
		UUID userId = requirePrincipal(authentication).id();
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private UserPlan effectivePlan(AppUser user) {
		return user.getPlan() == null ? UserPlan.FREE : user.getPlan();
	}

	private static final class InsightCounterWindow {
		private volatile long windowStart;
		private final AtomicInteger counter;
		private volatile long lastRequestAt;
		private volatile long dayStart;
		private final AtomicInteger dayCounter;

		private InsightCounterWindow(long windowStart, AtomicInteger counter, long lastRequestAt, long dayStart, AtomicInteger dayCounter) {
			this.windowStart = windowStart;
			this.counter = counter;
			this.lastRequestAt = lastRequestAt;
			this.dayStart = dayStart;
			this.dayCounter = dayCounter;
		}
	}
}
