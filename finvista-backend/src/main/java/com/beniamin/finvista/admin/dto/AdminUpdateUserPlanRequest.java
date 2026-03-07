package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.user.UserPlan;
import jakarta.validation.constraints.NotNull;

public record AdminUpdateUserPlanRequest(
	@NotNull UserPlan plan
) {
}
