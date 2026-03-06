package com.beniamin.finvista.currency.dto;

import java.time.Instant;
import java.time.LocalDate;

public record CurrencySyncStatusResponse(
	boolean enabled,
	String providerBaseUrl,
	String baseCurrency,
	LocalDate lastRateDate,
	Instant lastSuccessfulSyncAt,
	String lastError
) {
}
