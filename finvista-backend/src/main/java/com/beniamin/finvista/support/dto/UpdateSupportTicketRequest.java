package com.beniamin.finvista.support.dto;

import com.beniamin.finvista.support.SupportTicketPriority;
import com.beniamin.finvista.support.SupportTicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateSupportTicketRequest(
	@NotNull(message = "Status is required")
	SupportTicketStatus status,
	SupportTicketPriority priority,
	@Size(max = 255, message = "Assigned admin email must be at most 255 characters")
	String assignedAdminEmail,
	List<@Size(max = 40, message = "Tag must be at most 40 characters") String> tags,
	@Size(max = 4000, message = "Public reply must be at most 4000 characters")
	String publicReply,
	@Size(max = 4000, message = "Admin note must be at most 4000 characters")
	String internalNote
) {
}
