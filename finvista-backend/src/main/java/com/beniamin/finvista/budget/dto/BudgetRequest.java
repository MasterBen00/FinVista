package com.beniamin.finvista.budget.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record BudgetRequest(
	@NotBlank @Size(max = 60) String category,
	@NotNull @Min(1) @Max(12) Integer month,
	@NotNull @Min(1970) @Max(2200) Integer year,
	@NotNull @DecimalMin("0.01") BigDecimal amount,
	@NotBlank @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
	@NotNull @Min(1) @Max(100) Integer alertThresholdPercent
) {
}
