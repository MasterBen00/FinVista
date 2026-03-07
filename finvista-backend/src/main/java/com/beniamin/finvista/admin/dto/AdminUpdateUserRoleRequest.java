package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.user.UserRole;
import jakarta.validation.constraints.NotNull;

public record AdminUpdateUserRoleRequest(
	@NotNull UserRole role
) {
}
