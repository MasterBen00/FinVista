package com.beniamin.finvista.report.dto;

import com.beniamin.finvista.report.ReportScheduleFrequency;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateReportScheduleRequest(
	@NotBlank String templateKey,
	@NotNull ReportScheduleFrequency frequency,
	@NotBlank @Pattern(regexp = "^[A-Za-z_]+/[A-Za-z_]+$") String timezone,
	@NotBlank @Email String emailTo
) {
}
