package com.beniamin.finvista.onboarding.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CompleteOnboardingRequest(
	@Size(min = 2, max = 120) String fullName,
	@Pattern(regexp = "^[A-Za-z]{3}$", message = "defaultCurrency must be a 3-letter code") String defaultCurrency,
	@Pattern(regexp = "^(en|bn)$", message = "language must be en or bn") String language,
	boolean seedSampleData,
	@Valid List<OnboardingBudgetSetupItem> budgets
) {
}
