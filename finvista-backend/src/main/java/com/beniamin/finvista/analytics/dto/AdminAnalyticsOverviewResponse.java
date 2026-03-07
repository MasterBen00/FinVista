package com.beniamin.finvista.analytics.dto;

import java.time.LocalDate;
import java.util.List;

public record AdminAnalyticsOverviewResponse(
	LocalDate fromDate,
	LocalDate toDate,
	List<AdminAnalyticsFunnelStageResponse> funnel,
	List<AdminAnalyticsEventCountResponse> topEvents
) {
}
