package com.beniamin.finvista.email;

import org.springframework.stereotype.Service;

@Service
public class EmailTemplateService {
	public String passwordResetSubject(String language) {
		return isBn(language) ? "FinVista password reset" : "Reset your FinVista password";
	}

	public String passwordResetText(String fullName, String resetUrl, String language) {
		String safeName = safeName(fullName);
		if (isBn(language)) {
			return """
				Hello %s,

				Apnar FinVista password reset request peyechi.

				Nicher link e click kore notun password set korun:
				%s

				Jodi apni request na koren, tahole eta ignore korte paren.
				""".formatted(safeName, resetUrl);
		}
		return """
			Hello %s,

			We received a request to reset your FinVista password.

			Use this link to set a new password:
			%s

			If you did not request this, you can ignore this email.
			""".formatted(safeName, resetUrl);
	}

	public String passwordResetHtml(String fullName, String resetUrl, String language) {
		String safeName = safeName(fullName);
		String line1 = isBn(language)
			? "Apnar FinVista password reset request peyechi."
			: "We received a request to reset your FinVista password.";
		String line2 = isBn(language)
			? "Nicher button e click kore notun password set korun."
			: "Use the button below to set a new password.";
		String action = isBn(language) ? "Password Reset" : "Reset Password";
		return baseHtml("FinVista", safeName, line1, line2, action, resetUrl);
	}

	public String notificationText(String fullName, String title, String body, String language) {
		String safeName = safeName(fullName);
		if (isBn(language)) {
			return """
				Hello %s,

				%s

				%s

				- FinVista
				""".formatted(safeName, safe(title), safe(body));
		}
		return """
			Hello %s,

			%s

			%s

			- FinVista
			""".formatted(safeName, safe(title), safe(body));
	}

	public String notificationHtml(String fullName, String title, String body) {
		return baseHtml("FinVista Notification", safeName(fullName), safe(title), safe(body), null, null);
	}

	private String baseHtml(String header, String name, String line1, String line2, String actionText, String actionUrl) {
		String action = "";
		if (actionText != null && actionUrl != null) {
			action = "<p style=\"margin:24px 0\"><a href=\"" + actionUrl + "\" style=\"background:#0f766e;color:#fff;padding:10px 16px;border-radius:8px;text-decoration:none;font-weight:600\">" + actionText + "</a></p>";
		}
		return """
			<!doctype html>
			<html>
			  <body style="margin:0;padding:0;background:#f4f6f8;font-family:Arial,sans-serif;color:#111827">
			    <table width="100%%" cellpadding="0" cellspacing="0" style="padding:24px">
			      <tr>
			        <td align="center">
			          <table width="600" cellpadding="0" cellspacing="0" style="background:#ffffff;border-radius:14px;padding:28px">
			            <tr><td style="font-size:22px;font-weight:700;color:#0f766e;padding-bottom:12px">%s</td></tr>
			            <tr><td style="font-size:15px;padding-bottom:12px">Hello %s,</td></tr>
			            <tr><td style="font-size:15px;padding-bottom:8px">%s</td></tr>
			            <tr><td style="font-size:15px;padding-bottom:8px">%s</td></tr>
			            <tr><td>%s</td></tr>
			            <tr><td style="font-size:12px;color:#6b7280;padding-top:16px">This email was sent by FinVista.</td></tr>
			          </table>
			        </td>
			      </tr>
			    </table>
			  </body>
			</html>
			""".formatted(safe(header), safe(name), safe(line1), safe(line2), action);
	}

	private String safeName(String fullName) {
		if (fullName == null || fullName.isBlank()) {
			return "there";
		}
		return fullName.trim();
	}

	private String safe(String value) {
		return value == null ? "" : value.trim();
	}

	private boolean isBn(String language) {
		return "bn".equalsIgnoreCase(language == null ? "" : language.trim());
	}
}
