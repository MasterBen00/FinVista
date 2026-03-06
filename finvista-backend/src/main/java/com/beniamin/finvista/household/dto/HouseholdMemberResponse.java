package com.beniamin.finvista.household.dto;

import com.beniamin.finvista.household.HouseholdRole;
import java.time.Instant;
import java.util.UUID;

public record HouseholdMemberResponse(
	UUID userId,
	String email,
	String fullName,
	HouseholdRole role,
	Instant joinedAt
) {
}
