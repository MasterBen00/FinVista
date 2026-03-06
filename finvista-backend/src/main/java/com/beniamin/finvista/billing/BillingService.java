package com.beniamin.finvista.billing;

import com.beniamin.finvista.auth.UserMapper;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.PlanAccessService;
import com.beniamin.finvista.user.UserPlan;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(BillingProperties.class)
public class BillingService {
	private final AppUserRepository appUserRepository;
	private final PlanAccessService planAccessService;
	private final UserMapper userMapper;
	private final BillingProperties billingProperties;

	@Transactional(readOnly = true)
	public UserProfileResponse currentPlan(Authentication authentication) {
		AppUser user = planAccessService.requireUser(authentication);
		return userMapper.toProfileResponse(user);
	}

	@Transactional
	public UserProfileResponse upgradeMock(Authentication authentication) {
		if (!billingProperties.upgradeMockEnabled()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "UPGRADE_DISABLED", "Mock upgrade is disabled");
		}
		AppUser user = planAccessService.requireUser(authentication);
		user.setPlan(UserPlan.PRO);
		return userMapper.toProfileResponse(appUserRepository.save(user));
	}

	@Transactional
	public UserProfileResponse downgradeMock(Authentication authentication) {
		AppUser user = planAccessService.requireUser(authentication);
		user.setPlan(UserPlan.FREE);
		return userMapper.toProfileResponse(appUserRepository.save(user));
	}
}
