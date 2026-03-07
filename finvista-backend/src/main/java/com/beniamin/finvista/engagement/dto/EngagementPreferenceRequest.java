package com.beniamin.finvista.engagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record EngagementPreferenceRequest(
	@NotBlank @Pattern(regexp = "^[A-Za-z]+/[A-Za-z_]+$") String timezone,
	boolean weeklySummaryEmailEnabled,
	boolean nudgeOptIn
) {
}
