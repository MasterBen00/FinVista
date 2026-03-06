package com.beniamin.finvista.user;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.plan.PlanPolicyService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanAccessService {
	private final AppUserRepository appUserRepository;
	private final PlanPolicyService planPolicyService;

	@Transactional(readOnly = true)
	public AppUser requireUser(Authentication authentication) {
		UUID userId = requirePrincipal(authentication).id();
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	@Transactional(readOnly = true)
	public UserPlan effectivePlan(Authentication authentication) {
		return planPolicyService.effectivePolicy(requireUser(authentication)).effectivePlan();
	}

	public UserPlan effectivePlan(AppUser user) {
		return planPolicyService.effectivePolicy(user).effectivePlan();
	}

	@Transactional(readOnly = true)
	public void requirePro(Authentication authentication, String featureCode, String featureLabel) {
		AppUser user = requireUser(authentication);
		planPolicyService.requireFeature(planPolicyService.effectivePolicy(user), featureCode, featureLabel);
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}
}
