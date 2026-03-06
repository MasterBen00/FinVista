package com.beniamin.finvista.currency;

import com.beniamin.finvista.currency.dto.CurrencySyncStatusResponse;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/currency-sync")
@RequiredArgsConstructor
public class CurrencyStatusController {
	private final CurrencyProperties currencyProperties;
	private final ExchangeRateSnapshotRepository snapshotRepository;
	private final ExchangeRateSyncService exchangeRateSyncService;

	@GetMapping("/status")
	public ResponseEntity<CurrencySyncStatusResponse> status() {
		String baseCurrency = normalizeCurrency(currencyProperties.baseCurrency());
		var latest = snapshotRepository.findFirstByBaseCurrencyOrderByRateDateDesc(baseCurrency).orElse(null);
		return ResponseEntity.ok(new CurrencySyncStatusResponse(
			currencyProperties.enabled(),
			currencyProperties.baseUrl(),
			baseCurrency,
			latest == null ? null : latest.getRateDate(),
			exchangeRateSyncService.lastSuccessfulSyncAt(),
			exchangeRateSyncService.lastError()
		));
	}

	private String normalizeCurrency(String currency) {
		if (currency == null || currency.isBlank()) {
			return "USD";
		}
		return currency.trim().toUpperCase(Locale.ROOT);
	}
}
