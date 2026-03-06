package com.beniamin.finvista.billing;

import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.billing.dto.CheckoutSessionResponse;
import com.beniamin.finvista.billing.dto.CreateCheckoutSessionRequest;
import com.beniamin.finvista.billing.dto.PricingPlanResponse;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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

	@GetMapping("/pricing")
	public ResponseEntity<java.util.List<PricingPlanResponse>> pricing() {
		return ResponseEntity.ok(billingService.pricingPlans());
	}

	@PostMapping("/checkout-session")
	public ResponseEntity<CheckoutSessionResponse> createCheckoutSession(
		Authentication authentication,
		@Valid @RequestBody CreateCheckoutSessionRequest request
	) {
		return ResponseEntity.ok(billingService.createCheckoutSession(authentication, request));
	}

	@PostMapping("/checkout-session/{id}/simulate-success")
	public ResponseEntity<UserProfileResponse> simulateSuccess(Authentication authentication, @PathVariable UUID id) {
		return ResponseEntity.ok(billingService.completeMockCheckout(authentication, id));
	}

	@PostMapping("/webhook/{provider}")
	public ResponseEntity<Void> webhook(
		@PathVariable String provider,
		@RequestBody(required = false) String payload,
		@RequestHeader Map<String, String> headers
	) {
		billingService.handleWebhook(provider, payload, headers);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/downgrade")
	public ResponseEntity<UserProfileResponse> downgrade(Authentication authentication) {
		return ResponseEntity.ok(billingService.downgrade(authentication));
	}
}
