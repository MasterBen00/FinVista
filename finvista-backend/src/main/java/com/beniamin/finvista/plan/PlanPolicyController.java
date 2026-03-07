package com.beniamin.finvista.plan;

import com.beniamin.finvista.plan.dto.PlanPolicyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/plan")
@RequiredArgsConstructor
public class PlanPolicyController {
	private final PlanPolicyService planPolicyService;

	@GetMapping("/policy")
	public ResponseEntity<PlanPolicyResponse> current(Authentication authentication) {
		return ResponseEntity.ok(planPolicyService.currentPolicy(authentication));
	}
}
