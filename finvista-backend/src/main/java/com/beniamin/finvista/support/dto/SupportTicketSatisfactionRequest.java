package com.beniamin.finvista.support.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record SupportTicketSatisfactionRequest(
	@Min(value = 1, message = "Rating must be at least 1")
	@Max(value = 5, message = "Rating must be at most 5")
	Integer rating,
	@Size(max = 600, message = "Feedback note must be at most 600 characters")
	String note
) {
}
