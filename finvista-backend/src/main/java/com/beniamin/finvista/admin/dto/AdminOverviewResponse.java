package com.beniamin.finvista.admin.dto;

public record AdminOverviewResponse(
	long totalUsers,
	long proUsers,
	long freeUsers,
	long households,
	long transactionsThisMonth,
	long failedEmailDeliveries,
	long openSupportTickets,
	long overdueSupportTickets
) {
}
