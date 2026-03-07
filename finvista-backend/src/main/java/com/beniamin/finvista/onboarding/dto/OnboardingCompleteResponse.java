package com.beniamin.finvista.onboarding.dto;

import java.time.Instant;

public record OnboardingCompleteResponse(
	boolean completed,
	Instant completedAt,
	boolean sampleDataSeeded,
	int budgetsCreated
) {
}
