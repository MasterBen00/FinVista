package com.beniamin.finvista.goal.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record SavingsContributionRequest(
	@NotNull @DecimalMin("0.01") BigDecimal amount
) {
}
