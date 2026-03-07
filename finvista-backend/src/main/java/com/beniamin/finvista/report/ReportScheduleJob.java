package com.beniamin.finvista.report;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReportScheduleJob {
	private final ReportService reportService;

	@Scheduled(fixedDelayString = "${app.report.schedule-worker-delay-ms:300000}")
	public void run() {
		int sent = reportService.processDueSchedules();
		if (sent > 0) {
			log.info("Processed {} scheduled report email(s)", sent);
		}
	}
}
