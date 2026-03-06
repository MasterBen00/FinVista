package com.beniamin.finvista.user;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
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

	@Transactional(readOnly = true)
	public AppUser requireUser(Authentication authentication) {
		UUID userId = requirePrincipal(authentication).id();
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	@Transactional(readOnly = true)
	public UserPlan effectivePlan(Authentication authentication) {
		return effectivePlan(requireUser(authentication));
	}

	public UserPlan effectivePlan(AppUser user) {
		return user.getPlan() == null ? UserPlan.FREE : user.getPlan();
	}

	@Transactional(readOnly = true)
	public void requirePro(Authentication authentication, String featureCode, String featureLabel) {
		AppUser user = requireUser(authentication);
		if (effectivePlan(user) != UserPlan.PRO) {
			throw new ApiException(
				HttpStatus.PAYMENT_REQUIRED,
				"PLAN_UPGRADE_REQUIRED",
				featureLabel + " is available on Pro plan. Upgrade required. (" + featureCode + ")"
			);
		}
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}
}
