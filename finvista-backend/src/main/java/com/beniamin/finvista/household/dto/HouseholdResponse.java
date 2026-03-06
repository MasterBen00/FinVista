package com.beniamin.finvista.household.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record HouseholdResponse(
	UUID id,
	String name,
	UUID ownerUserId,
	Instant createdAt,
	List<HouseholdMemberResponse> members
) {
}
