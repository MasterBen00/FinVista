package com.beniamin.finvista.category.dto;

import com.beniamin.finvista.transaction.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest(
	@NotBlank @Size(max = 60) String name,
	@NotNull TransactionType type,
	@NotBlank @Pattern(regexp = "^#?[0-9A-Fa-f]{6}$", message = "Color must be a valid hex value") String color,
	@NotBlank @Size(max = 80) String icon
) {
}
