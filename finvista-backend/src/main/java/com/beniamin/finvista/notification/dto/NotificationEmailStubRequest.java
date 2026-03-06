package com.beniamin.finvista.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotificationEmailStubRequest(
	@NotBlank @Email String toEmail,
	@NotBlank @Size(max = 120) String subject,
	@NotBlank @Size(max = 2000) String body
) {
}
