package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.user.UserPlan;
import java.time.Instant;
import java.util.UUID;

public record AdminUserItemResponse(
	UUID id,
	String email,
	String fullName,
	String defaultCurrency,
	String language,
	UserPlan plan,
	Instant createdAt
) {
}
