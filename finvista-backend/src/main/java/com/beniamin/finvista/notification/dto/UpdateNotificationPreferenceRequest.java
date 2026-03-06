package com.beniamin.finvista.notification.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateNotificationPreferenceRequest(
	@NotNull(message = "budgetAlertEmail is required")
	Boolean budgetAlertEmail,
	@NotNull(message = "savingsGoalEmail is required")
	Boolean savingsGoalEmail,
	@NotNull(message = "recurringEmail is required")
	Boolean recurringEmail,
	@NotNull(message = "systemEmail is required")
	Boolean systemEmail
) {
}
