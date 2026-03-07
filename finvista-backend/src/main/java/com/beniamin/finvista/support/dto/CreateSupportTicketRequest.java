package com.beniamin.finvista.support.dto;

import com.beniamin.finvista.support.SupportTicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSupportTicketRequest(
	@NotBlank(message = "Subject is required")
	@Size(max = 140, message = "Subject must be at most 140 characters")
	String subject,
	@NotBlank(message = "Category is required")
	@Size(max = 40, message = "Category must be at most 40 characters")
	String category,
	@NotBlank(message = "Message is required")
	@Size(min = 10, max = 5000, message = "Message must be between 10 and 5000 characters")
	String message,
	@NotNull(message = "Priority is required")
	SupportTicketPriority priority
) {
}
