package com.beniamin.finvista.plan;

import com.beniamin.finvista.plan.dto.PlanPolicyResponse;
import com.beniamin.finvista.plan.dto.UpdatePlanOverrideRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
		Authentication authentication,
		@RequestParam String email
	) {
		return ResponseEntity.ok(planPolicyService.policyByEmail(email));
	}

	@PutMapping
	public ResponseEntity<PlanPolicyResponse> updatePolicy(
		Authentication authentication,
		@Valid @RequestBody UpdatePlanOverrideRequest request
	) {
		String actor = planPolicyService.actorEmail(authentication);
		return ResponseEntity.ok(planPolicyService.updateOverride(actor, request));
	}
}
