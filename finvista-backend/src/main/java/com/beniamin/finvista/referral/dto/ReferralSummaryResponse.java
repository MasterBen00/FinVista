package com.beniamin.finvista.referral.dto;

public record ReferralSummaryResponse(
	String referralCode,
	String referralLink,
	long successfulReferrals,
	int rewardCredits,
	int eligiblePendingRewards
) {
}
