package com.beniamin.finvista.notification.dto;

public record NotificationPreferenceResponse(
	boolean budgetAlertEmail,
	boolean savingsGoalEmail,
	boolean recurringEmail,
	boolean systemEmail
) {
}
