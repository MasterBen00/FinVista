package com.beniamin.finvista.auth.dto;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
	UUID id,
	String email,
	String fullName,
	String defaultCurrency,
	String language,
	String plan,
	String role,
	boolean onboardingCompleted,
	String referralCode,
	Instant createdAt
) {
}
