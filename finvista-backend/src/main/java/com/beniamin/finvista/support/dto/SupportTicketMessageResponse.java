package com.beniamin.finvista.support.dto;

import com.beniamin.finvista.support.SupportTicketMessageAuthorRole;
import java.time.Instant;
import java.util.UUID;

public record SupportTicketMessageResponse(
	UUID id,
	SupportTicketMessageAuthorRole authorRole,
	String authorName,
	boolean internal,
	String message,
	Instant createdAt
) {
}
