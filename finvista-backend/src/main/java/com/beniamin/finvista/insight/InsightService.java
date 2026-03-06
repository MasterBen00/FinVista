package com.beniamin.finvista.insight;

import com.beniamin.finvista.ai.AiProperties;
import com.beniamin.finvista.ai.AiProviderClient;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.insight.dto.InsightItemResponse;
import com.beniamin.finvista.insight.dto.InsightStatusResponse;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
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
	private final List<AiProviderClient> aiProviderClients;
	private final AiProperties aiProperties;
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final ConcurrentHashMap<UUID, InsightCounterWindow> userInsightBuckets = new ConcurrentHashMap<>();
	private volatile Instant lastSuccessAt;
	private volatile String lastError;

	@Transactional(readOnly = true)
	public List<InsightItemResponse> generateInsights(Authentication authentication, Integer days) {
		int effectiveDays = days == null ? 60 : days;
		if (effectiveDays < 30 || effectiveDays > 90) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "days must be between 30 and 90");
		}
		UUID userId = requirePrincipal(authentication).id();
		enforceGuardrails(userId);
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
		String provider = aiProperties.provider() == null ? "groq" : aiProperties.provider();
		AiProviderClient client = aiProviderClients.stream()
			.filter(item -> item.supports(provider))
			.findFirst()
			.orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_PROVIDER_NOT_SUPPORTED", "Unsupported AI provider: " + provider));

		String raw;
		try {
			raw = client.generate(prompt);
		} catch (ApiException ex) {
			lastError = ex.getMessage();
			throw ex;
		} catch (Exception ex) {
			log.warn("AI generation failed", ex);
			lastError = ex.getMessage();
			throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_GENERATION_FAILED", "Failed to generate insights");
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
	public InsightStatusResponse status() {
		String provider = configuredProvider();
		boolean supported = aiProviderClients.stream().anyMatch(item -> item.supports(provider));
		boolean healthy = supported && (lastError == null || lastError.isBlank());
		return new InsightStatusResponse(
			provider,
			supported,
			healthy,
			lastSuccessAt,
			lastError,
			cooldownSeconds(),
			maxRequestsPerWindow(),
			windowSeconds()
		);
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

	private void enforceGuardrails(UUID userId) {
		long now = Instant.now().getEpochSecond();
		long window = windowSeconds();
		int maxRequests = maxRequestsPerWindow();
		int cooldown = cooldownSeconds();
		InsightCounterWindow counterWindow = userInsightBuckets.computeIfAbsent(
			userId,
			ignored -> new InsightCounterWindow(now, new AtomicInteger(0), 0)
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
			int count = counterWindow.counter.incrementAndGet();
			if (count > maxRequests) {
				throw new ApiException(
					HttpStatus.TOO_MANY_REQUESTS,
					"INSIGHT_RATE_LIMITED",
					"Insight request limit reached. Try again in the next window."
				);
			}
			counterWindow.lastRequestAt = now;
		}
	}

	private String configuredProvider() {
		return aiProperties.provider() == null ? "groq" : aiProperties.provider().trim().toLowerCase();
	}

	private int cooldownSeconds() {
		if (aiProperties.guardrail() == null || aiProperties.guardrail().cooldownSeconds() <= 0) {
			return 30;
		}
		return aiProperties.guardrail().cooldownSeconds();
	}

	private int maxRequestsPerWindow() {
		if (aiProperties.guardrail() == null || aiProperties.guardrail().maxRequestsPerWindow() <= 0) {
			return 8;
		}
		return aiProperties.guardrail().maxRequestsPerWindow();
	}

	private int windowSeconds() {
		if (aiProperties.guardrail() == null || aiProperties.guardrail().windowSeconds() <= 0) {
			return 3600;
		}
		return aiProperties.guardrail().windowSeconds();
	}

	private static final class InsightCounterWindow {
		private volatile long windowStart;
		private final AtomicInteger counter;
		private volatile long lastRequestAt;

		private InsightCounterWindow(long windowStart, AtomicInteger counter, long lastRequestAt) {
			this.windowStart = windowStart;
			this.counter = counter;
			this.lastRequestAt = lastRequestAt;
		}
	}
}
