package com.beniamin.finvista.admin.dto;

public record AdminRuntimeConfigResponse(
	String billingProvider,
	String billingCurrency,
	String billingProMonthlyPrice,
	String mailProvider,
	String mailFailoverOrder,
	boolean redisRateLimitEnabled,
	String redisRateLimitPrefix,
	String recurringCron,
	String currencySyncCron
) {
}
