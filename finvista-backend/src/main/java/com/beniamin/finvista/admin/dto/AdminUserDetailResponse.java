package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.user.UserPlan;
import com.beniamin.finvista.user.UserRole;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AdminUserDetailResponse(
	UUID id,
	String email,
	String fullName,
	String defaultCurrency,
	String language,
	String timezone,
	UserPlan plan,
	UserRole role,
	boolean suspended,
	String suspendedReason,
	Instant suspendedAt,
	boolean weeklySummaryEmailEnabled,
	boolean nudgeOptIn,
	long totalTransactions,
	LocalDate lastTransactionDate,
	long totalSessions,
	long activeSessions,
	Instant createdAt
) {
}
