package com.beniamin.finvista.currency;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CurrencyConversionService {
	private static final Map<String, BigDecimal> RATE_TO_BDT = Map.of(
		"BDT", BigDecimal.ONE,
		"USD", new BigDecimal("121.00"),
		"EUR", new BigDecimal("132.00"),
		"GBP", new BigDecimal("155.00"),
		"INR", new BigDecimal("1.45"),
		"AED", new BigDecimal("33.00"),
		"SAR", new BigDecimal("32.20")
	);
	private final ExchangeRateSnapshotRepository snapshotRepository;
	private final CurrencyProperties currencyProperties;

	public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency) {
		return convert(amount, fromCurrency, toCurrency, LocalDate.now(ZoneOffset.UTC));
	}

	@Transactional(readOnly = true)
	public BigDecimal convert(BigDecimal amount, String fromCurrency, String toCurrency, LocalDate rateDate) {
		if (amount == null) {
			return BigDecimal.ZERO;
		}
		String from = normalize(fromCurrency);
		String to = normalize(toCurrency);
		if (from.equals(to)) {
			return amount.setScale(2, RoundingMode.HALF_UP);
		}

		Map<String, BigDecimal> rateMap = resolveRates(rateDate);
		BigDecimal fromRate = rateMap.get(from);
		BigDecimal toRate = rateMap.get(to);
		if (fromRate == null || toRate == null) {
			return fallbackConvert(amount, from, to);
		}

		return amount.multiply(toRate).divide(fromRate, 2, RoundingMode.HALF_UP);
	}

	private String normalize(String currency) {
		if (currency == null || currency.isBlank()) {
			return "BDT";
		}
		return currency.trim().toUpperCase(Locale.ROOT);
	}

	private Map<String, BigDecimal> resolveRates(LocalDate rateDate) {
		if (!currencyProperties.enabled()) {
			return Map.of();
		}
		String baseCurrency = normalizeBaseCurrency(currencyProperties.baseCurrency());
		LocalDate effectiveDate = rateDate == null ? LocalDate.now(ZoneOffset.UTC) : rateDate;
		return snapshotRepository
			.findFirstByBaseCurrencyAndRateDateLessThanEqualOrderByRateDateDesc(baseCurrency, effectiveDate)
			.map(snapshot -> {
				Map<String, BigDecimal> map = new HashMap<>();
				map.put(baseCurrency, BigDecimal.ONE);
				for (ExchangeRateItem item : snapshot.getItems()) {
					map.put(normalize(item.getCurrency()), item.getRate());
				}
				return map;
			})
			.orElse(Map.of());
	}

	private BigDecimal fallbackConvert(BigDecimal amount, String from, String to) {
		BigDecimal fromRate = RATE_TO_BDT.get(from);
		BigDecimal toRate = RATE_TO_BDT.get(to);
		if (fromRate == null || toRate == null) {
			return amount.setScale(2, RoundingMode.HALF_UP);
		}
		BigDecimal inBdt = amount.multiply(fromRate);
		return inBdt.divide(toRate, 2, RoundingMode.HALF_UP);
	}

	private String normalizeBaseCurrency(String currency) {
		if (currency == null || currency.isBlank()) {
			return "USD";
		}
		return currency.trim().toUpperCase(Locale.ROOT);
	}
}
