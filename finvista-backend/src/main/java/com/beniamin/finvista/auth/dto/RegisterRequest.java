package com.beniamin.finvista.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
	@NotBlank @Size(min = 2, max = 120) String fullName,
	@NotBlank @Email @Size(max = 255) String email,
	@NotBlank
	@Size(min = 8, max = 72)
	@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Password must include letters and numbers")
	String password,
	@Size(max = 32) String referralCode
) {
}
