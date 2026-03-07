package com.beniamin.finvista.referral.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimReferralRequest(
	@NotBlank @Size(max = 32) String referralCode
) {
}

