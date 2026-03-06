package com.beniamin.finvista.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetConfirmRequest(
	@NotBlank String token,
	@NotBlank
	@Size(min = 8, max = 72)
	@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Password must include letters and numbers")
	String newPassword
) {
}
