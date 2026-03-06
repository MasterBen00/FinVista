package com.beniamin.finvista.email;

import org.springframework.stereotype.Service;

@Service
public class EmailTemplateService {
	public String passwordResetSubject() {
		return "Reset your FinVista password";
	}

	public String passwordResetText(String fullName, String resetUrl) {
		String safeName = fullName == null || fullName.isBlank() ? "there" : fullName.trim();
		return """
			Hello %s,

			We received a request to reset your FinVista password.

			Use this link to set a new password:
			%s

			If you did not request this, you can ignore this email.
			This link will expire shortly for security reasons.
			""".formatted(safeName, resetUrl);
	}

	public String notificationText(String fullName, String title, String body) {
		String safeName = fullName == null || fullName.isBlank() ? "there" : fullName.trim();
		return """
			Hello %s,

			%s

			%s

			- FinVista
			""".formatted(safeName, safe(title), safe(body));
	}

	private String safe(String value) {
		return value == null ? "" : value.trim();
	}
}
