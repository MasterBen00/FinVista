package com.beniamin.finvista.support.dto;

import com.beniamin.finvista.support.SupportTicketPriority;
import com.beniamin.finvista.support.SupportTicketStatus;
import java.time.Instant;
import java.util.UUID;

public record SupportTicketResponse(
	UUID id,
	String subject,
	String category,
	String message,
	SupportTicketPriority priority,
	SupportTicketStatus status,
	String adminNote,
	Instant resolvedAt,
	Instant createdAt,
	Instant updatedAt
) {
}
