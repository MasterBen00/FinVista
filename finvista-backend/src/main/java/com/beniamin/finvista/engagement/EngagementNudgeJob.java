package com.beniamin.finvista.engagement;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EngagementNudgeJob {
	private final EngagementService engagementService;

	@Scheduled(cron = "${app.engagement.inactivity-cron:0 0 20 * * *}")
	public void inactivityNudgeJob() {
		try {
			engagementService.dispatchInactivityNudges();
		} catch (Exception ex) {
			log.warn("Failed inactivity nudge dispatch", ex);
		}
	}

	@Scheduled(cron = "${app.engagement.weekly-summary-cron:0 0 9 * * MON}")
	public void weeklySummaryJob() {
		try {
			engagementService.dispatchWeeklySummaryNudges();
		} catch (Exception ex) {
			log.warn("Failed weekly summary dispatch", ex);
		}
	}
}
