package com.beniamin.finvista.billing;

import com.beniamin.finvista.auth.dto.UserProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
public class BillingController {
	private final BillingService billingService;

	@GetMapping("/plan")
	public ResponseEntity<UserProfileResponse> plan(Authentication authentication) {
		return ResponseEntity.ok(billingService.currentPlan(authentication));
	}

	@PostMapping("/upgrade")
	public ResponseEntity<UserProfileResponse> upgrade(Authentication authentication) {
		return ResponseEntity.ok(billingService.upgradeMock(authentication));
	}

	@PostMapping("/downgrade")
	public ResponseEntity<UserProfileResponse> downgrade(Authentication authentication) {
		return ResponseEntity.ok(billingService.downgradeMock(authentication));
	}
}
