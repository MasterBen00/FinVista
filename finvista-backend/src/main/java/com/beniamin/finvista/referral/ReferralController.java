package com.beniamin.finvista.referral;

import com.beniamin.finvista.referral.dto.ClaimReferralRequest;
import com.beniamin.finvista.referral.dto.ReferralSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/referrals")
@RequiredArgsConstructor
public class ReferralController {
	private final ReferralService referralService;

	@GetMapping("/me")
	public ResponseEntity<ReferralSummaryResponse> me(Authentication authentication) {
		return ResponseEntity.ok(referralService.summary(authentication));
	}

	@PostMapping("/claim")
	public ResponseEntity<ReferralSummaryResponse> claim(
		Authentication authentication,
		@Valid @RequestBody ClaimReferralRequest request
	) {
		return ResponseEntity.ok(referralService.claim(authentication, request));
	}
}

