package com.beniamin.finvista.support.dto;

import com.beniamin.finvista.support.SupportTicketPriority;
import com.beniamin.finvista.support.SupportTicketStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminSupportTicketResponse(
	UUID id,
	UUID userId,
	String userEmail,
	String userName,
	String subject,
	String category,
	String message,
	SupportTicketPriority priority,
	SupportTicketStatus status,
	String publicReply,
	String internalNote,
	String assignedAdminEmail,
	List<String> tags,
	List<SupportTicketMessageResponse> messages,
	Instant resolvedAt,
	Instant firstResponseAt,
	Instant slaDueAt,
	Integer satisfactionRating,
	String satisfactionNote,
	Instant createdAt,
	Instant updatedAt
) {
}
