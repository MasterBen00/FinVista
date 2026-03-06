package com.beniamin.finvista.plan.dto;

import com.beniamin.finvista.user.UserPlan;

public record UpdatePlanOverrideRequest(
	String email,
	UserPlan planOverride,
	Boolean aiInsightsEnabled,
	Boolean advancedReportsEnabled,
	Boolean familySharingEnabled,
	Integer aiDailyLimit,
	Boolean clearOverride
) {
}
