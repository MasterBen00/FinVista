package com.beniamin.finvista.report.dto;

import com.beniamin.finvista.report.ReportScheduleFrequency;
import java.time.Instant;
import java.util.UUID;

public record ReportScheduleResponse(
	UUID id,
	String templateKey,
	ReportScheduleFrequency frequency,
	String timezone,
	String emailTo,
	boolean active,
	Instant nextRunAt,
	Instant createdAt
) {
}
