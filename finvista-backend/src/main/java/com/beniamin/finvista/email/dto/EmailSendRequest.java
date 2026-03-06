package com.beniamin.finvista.email.dto;

import java.util.UUID;

public record EmailSendRequest(
	UUID userId,
	String to,
	String subject,
	String textBody,
	String htmlBody,
	String templateKey,
	String language
) {
}
