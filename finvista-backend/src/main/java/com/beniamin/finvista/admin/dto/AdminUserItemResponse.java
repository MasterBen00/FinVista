package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.user.UserPlan;
import com.beniamin.finvista.user.UserRole;
import java.time.Instant;
import java.util.UUID;

public record AdminUserItemResponse(
	UUID id,
	String email,
	String fullName,
	String defaultCurrency,
	String language,
	UserPlan plan,
	UserRole role,
	boolean suspended,
	Instant createdAt
) {
}
