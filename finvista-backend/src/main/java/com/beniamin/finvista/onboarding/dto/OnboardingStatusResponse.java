package com.beniamin.finvista.onboarding.dto;

public record OnboardingStatusResponse(
	boolean completed,
	boolean hasTransactions,
	boolean hasBudgets,
	boolean hasCustomCategories,
	boolean sampleDataAvailable
) {
}

