package com.beniamin.finvista.plan.dto;

import com.beniamin.finvista.user.UserPlan;
import java.util.UUID;

public record PlanPolicyResponse(
	UUID userId,
	String email,
	UserPlan effectivePlan,
	boolean aiInsightsEnabled,
	boolean advancedReportsEnabled,
	boolean familySharingEnabled,
	int aiDailyLimit,
	int monthlyReportExports,
	int maxHouseholdMembers,
	int maxActiveReportSchedules,
	boolean hasOverride
) {
}
