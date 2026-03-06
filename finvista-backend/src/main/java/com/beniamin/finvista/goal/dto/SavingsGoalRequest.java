package com.beniamin.finvista.goal.dto;

import com.beniamin.finvista.goal.SavingsGoalStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SavingsGoalRequest(
	@NotBlank @Size(max = 120) String name,
	@NotNull @DecimalMin("0.01") BigDecimal targetAmount,
	@NotBlank @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
	LocalDate targetDate,
	@NotNull SavingsGoalStatus status
) {
}
