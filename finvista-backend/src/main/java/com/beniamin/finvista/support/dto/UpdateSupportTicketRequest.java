package com.beniamin.finvista.support.dto;

import com.beniamin.finvista.support.SupportTicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateSupportTicketRequest(
	@NotNull(message = "Status is required")
	SupportTicketStatus status,
	@Size(max = 4000, message = "Admin note must be at most 4000 characters")
	String adminNote
) {
}
