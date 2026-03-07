package com.beniamin.finvista.admin.dto;

import com.beniamin.finvista.user.UserPlan;
import com.beniamin.finvista.user.UserRole;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AdminUser360Response(
	UUID id,
	String maskedEmail,
	String fullName,
	UserPlan plan,
	UserRole role,
	String defaultCurrency,
	String language,
	String timezone,
	boolean suspended,
	Instant createdAt,
	long totalTransactions,
	LocalDate lastTransactionDate,
	long totalSessions,
	long activeSessions,
	long supportTicketCount,
	long unresolvedSupportTicketCount,
	boolean weeklySummaryEmailEnabled,
	boolean nudgeOptIn,
	List<AdminUser360EventItemResponse> recentEvents
) {
}
