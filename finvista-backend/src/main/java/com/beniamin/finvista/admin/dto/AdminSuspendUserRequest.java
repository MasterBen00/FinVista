package com.beniamin.finvista.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminSuspendUserRequest(
	@NotBlank @Size(min = 5, max = 255) String reason
) {
}
