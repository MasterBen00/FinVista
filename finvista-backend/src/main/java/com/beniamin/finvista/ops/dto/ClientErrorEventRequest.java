package com.beniamin.finvista.ops.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientErrorEventRequest(
	@NotBlank(message = "message is required")
	@Size(max = 2000, message = "message must be at most 2000 characters")
	String message,
	@Size(max = 10000, message = "stack must be at most 10000 characters")
	String stack,
	@Size(max = 1000, message = "url must be at most 1000 characters")
	String url,
	@Size(max = 120, message = "userAgent must be at most 120 characters")
	String userAgent,
	@Size(max = 20, message = "level must be at most 20 characters")
	String level
) {
}
