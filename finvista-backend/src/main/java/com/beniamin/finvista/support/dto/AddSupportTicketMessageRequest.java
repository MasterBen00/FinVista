package com.beniamin.finvista.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddSupportTicketMessageRequest(
	@NotBlank(message = "Message is required")
	@Size(min = 2, max = 5000, message = "Message must be between 2 and 5000 characters")
	String message,
	Boolean internal
) {
}
