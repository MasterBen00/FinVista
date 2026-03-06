package com.beniamin.finvista.currency;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExchangeRateSyncService {
	private final CurrencyProperties currencyProperties;
	private final ExchangeRateSnapshotRepository snapshotRepository;
	private final WebClient.Builder webClientBuilder;
	private volatile Instant lastSuccessfulSyncAt;
	private volatile String lastError;

	@Scheduled(cron = "${app.currency.sync-cron:0 15 0 * * *}")
	@Transactional
	public void syncDailyRates() {
		if (!currencyProperties.enabled()) {
			return;
		}
		syncRatesForDate(LocalDate.now(ZoneOffset.UTC));
	}

	@Transactional
	public void syncRatesForDate(LocalDate date) {
		String configuredBase = normalizeCurrency(currencyProperties.baseCurrency());
		if (snapshotRepository.existsByBaseCurrencyAndRateDate(configuredBase, date)) {
			return;
		}

		Map<String, BigDecimal> rates;
		try {
			Map<String, Object> payload = fetchRates(configuredBase);
			rates = parseRates(payload);
			if (rates.isEmpty()) {
				log.warn("Exchange rate sync skipped because response had no rates");
				lastError = "No rates returned from provider";
				return;
			}
		} catch (Exception ex) {
			lastError = ex.getMessage();
			log.warn("Exchange rate sync failed", ex);
			return;
		}

		ExchangeRateSnapshot snapshot = new ExchangeRateSnapshot();
		snapshot.setBaseCurrency(configuredBase);
		snapshot.setRateDate(date);
		if (!rates.containsKey(configuredBase)) {
			rates.put(configuredBase, BigDecimal.ONE);
		}
		for (Map.Entry<String, BigDecimal> entry : rates.entrySet()) {
			ExchangeRateItem item = new ExchangeRateItem();
			item.setSnapshot(snapshot);
			item.setCurrency(normalizeCurrency(entry.getKey()));
			item.setRate(entry.getValue());
			snapshot.getItems().add(item);
		}
		snapshotRepository.save(snapshot);
		lastSuccessfulSyncAt = Instant.now();
		lastError = null;
		log.info("Synced exchange rates for {} with {} currencies", date, rates.size());
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> fetchRates(String baseCurrency) {
		WebClient client = webClientBuilder.baseUrl(currencyProperties.baseUrl()).build();
		String apiKey = currencyProperties.apiKey();
		String path;
		if (apiKey != null && !apiKey.isBlank()) {
			path = "/v6/" + apiKey + "/latest/" + baseCurrency;
		} else {
			path = "/v6/latest/" + baseCurrency;
		}
		return client.get()
			.uri(path)
			.retrieve()
			.bodyToMono(Map.class)
			.block(Duration.ofSeconds(Math.max(5, currencyProperties.timeoutSeconds())));
	}

	@SuppressWarnings("unchecked")
	private Map<String, BigDecimal> parseRates(Map<String, Object> payload) {
		if (payload == null || payload.isEmpty()) {
			return Map.of();
		}
		Object result = payload.get("result");
		if (result instanceof String value && !"success".equalsIgnoreCase(value)) {
			log.warn("Exchange API result indicates failure: {}", value);
		}

		Object raw = payload.get("conversion_rates");
		if (!(raw instanceof Map<?, ?>)) {
			raw = payload.get("rates");
		}
		if (!(raw instanceof Map<?, ?> rateMap)) {
			return Map.of();
		}
		Map<String, BigDecimal> rates = new HashMap<>();
		for (Map.Entry<?, ?> entry : rateMap.entrySet()) {
			String currency = normalizeCurrency(String.valueOf(entry.getKey()));
			BigDecimal rate = toBigDecimal(entry.getValue());
			if (rate == null || rate.signum() <= 0) {
				continue;
			}
			rates.put(currency, rate);
		}
		return rates;
	}

	private BigDecimal toBigDecimal(Object value) {
		if (value == null) {
			return null;
		}
		try {
			return new BigDecimal(String.valueOf(value));
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private String normalizeCurrency(String currency) {
		if (currency == null || currency.isBlank()) {
			return "USD";
		}
		return currency.trim().toUpperCase(Locale.ROOT);
	}

	public Instant lastSuccessfulSyncAt() {
		return lastSuccessfulSyncAt;
	}

	public String lastError() {
		return lastError;
	}
}
