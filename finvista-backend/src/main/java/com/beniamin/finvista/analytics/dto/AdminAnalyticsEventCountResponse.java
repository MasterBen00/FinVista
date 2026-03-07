package com.beniamin.finvista.analytics.dto;

public record AdminAnalyticsEventCountResponse(
	String eventName,
	long total
) {
}
