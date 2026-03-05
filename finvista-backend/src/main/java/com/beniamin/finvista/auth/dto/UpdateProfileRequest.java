package com.beniamin.finvista.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
	@NotBlank @Size(min = 2, max = 120) String fullName,
	@NotBlank @Pattern(regexp = "^[A-Z]{3}$") String defaultCurrency,
	@NotBlank @Pattern(regexp = "^(en|bn)$") String language
) {
}
