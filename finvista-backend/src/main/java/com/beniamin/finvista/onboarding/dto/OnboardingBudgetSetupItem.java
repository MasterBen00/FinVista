package com.beniamin.finvista.onboarding.dto;

import com.beniamin.finvista.transaction.TransactionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record OnboardingBudgetSetupItem(
	@NotBlank @Size(max = 60) String category,
	@NotNull TransactionType type,
	@NotNull @DecimalMin("0.01") BigDecimal amount,
	@DecimalMin("1") @DecimalMax("100") Integer alertThresholdPercent
) {
}
