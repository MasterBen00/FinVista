package com.beniamin.finvista.analytics;

import com.beniamin.finvista.analytics.dto.AdminAnalyticsEventCountResponse;
import com.beniamin.finvista.analytics.dto.AdminAnalyticsFunnelStageResponse;
import com.beniamin.finvista.analytics.dto.AdminAnalyticsOverviewResponse;
import com.beniamin.finvista.analytics.dto.ProductAnalyticsEventRequest;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductAnalyticsService {
	private final ProductAnalyticsEventRepository repository;
	private final AppUserRepository appUserRepository;
	private final ObjectMapper objectMapper;

	private static final List<FunnelStage> DEFAULT_FUNNEL = List.of(
		new FunnelStage("signup_completed", "Signup Completed"),
		new FunnelStage("onboarding_completed", "Onboarding Completed"),
		new FunnelStage("transaction_created", "First Transaction"),
		new FunnelStage("report_viewed", "Report Viewed"),
		new FunnelStage("upgrade_checkout_started", "Upgrade Intent")
	);

	@Transactional
	public void track(Authentication authentication, ProductAnalyticsEventRequest request) {
		UserPrincipal principal = requirePrincipal(authentication);
		AppUser user = appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		ProductAnalyticsEvent event = new ProductAnalyticsEvent();
		event.setUser(user);
		event.setEventName(normalize(request.eventName()));
		event.setPagePath(normalizeOrNull(request.pagePath()));
		event.setSessionId(normalizeOrNull(request.sessionId()));
		event.setPropertiesJson(toJson(request.properties()));
		repository.save(event);
	}

	@Transactional(readOnly = true)
	public AdminAnalyticsOverviewResponse overview(LocalDate fromDate, LocalDate toDate) {
		LocalDate effectiveTo = toDate == null ? LocalDate.now(ZoneOffset.UTC) : toDate;
		LocalDate effectiveFrom = fromDate == null ? effectiveTo.minusDays(29) : fromDate;
		if (effectiveFrom.isAfter(effectiveTo)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "fromDate must be before or equal to toDate");
		}
		Instant fromAt = effectiveFrom.atStartOfDay().toInstant(ZoneOffset.UTC);
		Instant toAt = effectiveTo.plusDays(1).atStartOfDay().minusNanos(1).toInstant(ZoneOffset.UTC);

		Map<String, Long> byEvent = new LinkedHashMap<>();
		for (ProductAnalyticsEventRepository.EventCountRow row : repository.countByEventBetween(fromAt, toAt)) {
			byEvent.put(row.getEventName(), row.getTotal() == null ? 0L : row.getTotal());
		}

		Map<String, Long> byDistinctUsers = new LinkedHashMap<>();
		for (ProductAnalyticsEventRepository.EventCountRow row : repository.countDistinctUsersByEventNames(
			DEFAULT_FUNNEL.stream().map(FunnelStage::key).toList(),
			fromAt,
			toAt
		)) {
			byDistinctUsers.put(row.getEventName(), row.getTotal() == null ? 0L : row.getTotal());
		}

		List<AdminAnalyticsFunnelStageResponse> funnel = new ArrayList<>();
		long previous = 0;
		for (FunnelStage stage : DEFAULT_FUNNEL) {
			long current = byDistinctUsers.getOrDefault(stage.key(), 0L);
			BigDecimal conversion = previous <= 0
				? BigDecimal.valueOf(100)
				: BigDecimal.valueOf(current * 100.0 / previous).setScale(2, RoundingMode.HALF_UP);
			funnel.add(new AdminAnalyticsFunnelStageResponse(stage.key(), stage.label(), current, conversion));
			previous = current;
		}

		List<AdminAnalyticsEventCountResponse> topEvents = byEvent.entrySet().stream()
			.limit(12)
			.map(item -> new AdminAnalyticsEventCountResponse(item.getKey(), item.getValue()))
			.toList();

		return new AdminAnalyticsOverviewResponse(effectiveFrom, effectiveTo, funnel, topEvents);
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}

	private String toJson(Map<String, Object> properties) {
		if (properties == null || properties.isEmpty()) {
			return null;
		}
		try {
			String json = objectMapper.writeValueAsString(properties);
			return json.length() > 12_000 ? json.substring(0, 12_000) : json;
		} catch (Exception ignored) {
			return null;
		}
	}

	private String normalize(String value) {
		if (value == null || value.trim().isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "eventName is required");
		}
		return value.trim();
	}

	private String normalizeOrNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	private record FunnelStage(String key, String label) {}
}
