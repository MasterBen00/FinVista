package com.beniamin.finvista.household.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateHouseholdMemberPermissionRequest(
	@NotNull(message = "canViewTransactions is required")
	Boolean canViewTransactions,
	@NotNull(message = "canViewReports is required")
	Boolean canViewReports,
	@NotNull(message = "canViewBudgets is required")
	Boolean canViewBudgets
) {
}
