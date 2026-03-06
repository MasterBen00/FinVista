package com.beniamin.finvista.plan;

import com.beniamin.finvista.plan.dto.PlanPolicyResponse;
import com.beniamin.finvista.plan.dto.UpdatePlanOverrideRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/plan-policy")
@RequiredArgsConstructor
public class PlanPolicyAdminController {
	private final PlanPolicyService planPolicyService;

	@GetMapping
	public ResponseEntity<PlanPolicyResponse> getPolicy(
		@RequestHeader(name = "X-Admin-Key", required = false) String adminKey,
		@RequestParam String email
	) {
		planPolicyService.validateAdminKey(adminKey);
		return ResponseEntity.ok(planPolicyService.policyByEmail(email));
	}

	@PutMapping
	public ResponseEntity<PlanPolicyResponse> updatePolicy(
		@RequestHeader(name = "X-Admin-Key", required = false) String adminKey,
		@RequestHeader(name = "X-Admin-Email", required = false) String adminEmail,
		@Valid @RequestBody UpdatePlanOverrideRequest request
	) {
		planPolicyService.validateAdminKey(adminKey);
		String actor = adminEmail == null || adminEmail.isBlank() ? "admin@local" : adminEmail.trim();
		return ResponseEntity.ok(planPolicyService.updateOverride(actor, request));
	}
}
