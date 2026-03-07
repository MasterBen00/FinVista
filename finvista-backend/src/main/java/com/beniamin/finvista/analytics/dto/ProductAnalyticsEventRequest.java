package com.beniamin.finvista.analytics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record ProductAnalyticsEventRequest(
	@NotBlank(message = "eventName is required")
	@Size(max = 80, message = "eventName must be at most 80 characters")
	@Pattern(regexp = "^[a-zA-Z0-9_.:/-]{2,80}$", message = "eventName contains invalid characters")
	String eventName,
	@Size(max = 512, message = "pagePath must be at most 512 characters")
	String pagePath,
	@Size(max = 80, message = "sessionId must be at most 80 characters")
	String sessionId,
	Map<String, Object> properties
) {
}
