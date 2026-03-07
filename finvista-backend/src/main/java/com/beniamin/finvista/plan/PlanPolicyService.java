package com.beniamin.finvista.plan;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.plan.dto.PlanPolicyResponse;
import com.beniamin.finvista.plan.dto.UpdatePlanOverrideRequest;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.UserPlan;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(PlanPolicyProperties.class)
public class PlanPolicyService {
	private final PlanPolicyProperties planPolicyProperties;
	private final UserPlanOverrideRepository userPlanOverrideRepository;
	private final AppUserRepository appUserRepository;

	@Transactional(readOnly = true)
	public EffectivePolicy effectivePolicy(AppUser user) {
		UserPlanOverride override = userPlanOverrideRepository.findByUserId(user.getId()).orElse(null);
		UserPlan effectivePlan = override != null && override.getPlanOverride() != null
			? override.getPlanOverride()
			: (user.getPlan() == null ? UserPlan.FREE : user.getPlan());
		PlanPolicyProperties.PlanDefaults defaults = defaultsFor(effectivePlan);
		boolean aiEnabled = override != null && override.getFeatureAiInsightsEnabled() != null
			? override.getFeatureAiInsightsEnabled()
			: defaults.aiInsightsEnabled();
		boolean reportsEnabled = override != null && override.getFeatureAdvancedReportsEnabled() != null
			? override.getFeatureAdvancedReportsEnabled()
			: defaults.advancedReportsEnabled();
		boolean familyEnabled = override != null && override.getFeatureFamilySharingEnabled() != null
			? override.getFeatureFamilySharingEnabled()
			: defaults.familySharingEnabled();
		int aiDailyLimit = override != null && override.getAiDailyLimitOverride() != null
			? Math.max(0, override.getAiDailyLimitOverride())
			: Math.max(0, defaults.aiDailyLimit());
		return new EffectivePolicy(
			effectivePlan,
			aiEnabled,
			reportsEnabled,
			familyEnabled,
			aiDailyLimit,
			Math.max(0, defaults.monthlyReportExports()),
			Math.max(1, defaults.maxHouseholdMembers()),
			Math.max(0, defaults.maxActiveReportSchedules()),
			override != null
		);
	}

	@Transactional(readOnly = true)
	public EffectivePolicy effectivePolicy(Authentication authentication) {
		AppUser user = requireUser(authentication);
		return effectivePolicy(user);
	}

	@Transactional(readOnly = true)
	public PlanPolicyResponse policyByEmail(String email) {
		String normalized = normalizeEmail(email);
		AppUser user = appUserRepository.findByEmailIgnoreCase(normalized)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		EffectivePolicy policy = effectivePolicy(user);
		return new PlanPolicyResponse(
			user.getId(),
			user.getEmail(),
			policy.effectivePlan(),
			policy.aiInsightsEnabled(),
			policy.advancedReportsEnabled(),
			policy.familySharingEnabled(),
			policy.aiDailyLimit(),
			policy.monthlyReportExports(),
			policy.maxHouseholdMembers(),
			policy.maxActiveReportSchedules(),
			policy.hasOverride()
		);
	}

	@Transactional(readOnly = true)
	public PlanPolicyResponse currentPolicy(Authentication authentication) {
		AppUser user = requireUser(authentication);
		EffectivePolicy policy = effectivePolicy(user);
		return new PlanPolicyResponse(
			user.getId(),
			user.getEmail(),
			policy.effectivePlan(),
			policy.aiInsightsEnabled(),
			policy.advancedReportsEnabled(),
			policy.familySharingEnabled(),
			policy.aiDailyLimit(),
			policy.monthlyReportExports(),
			policy.maxHouseholdMembers(),
			policy.maxActiveReportSchedules(),
			policy.hasOverride()
		);
	}

	@Transactional
	public PlanPolicyResponse updateOverride(String adminEmail, UpdatePlanOverrideRequest request) {
		String normalized = normalizeEmail(request.email());
		AppUser user = appUserRepository.findByEmailIgnoreCase(normalized)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
		UserPlanOverride item = userPlanOverrideRepository.findByUserId(user.getId()).orElseGet(() -> {
			UserPlanOverride created = new UserPlanOverride();
			created.setUserId(user.getId());
			return created;
		});
		if (Boolean.TRUE.equals(request.clearOverride())) {
			userPlanOverrideRepository.delete(item);
			return policyByEmail(user.getEmail());
		}
		item.setPlanOverride(request.planOverride());
		item.setFeatureAiInsightsEnabled(request.aiInsightsEnabled());
		item.setFeatureAdvancedReportsEnabled(request.advancedReportsEnabled());
		item.setFeatureFamilySharingEnabled(request.familySharingEnabled());
		item.setAiDailyLimitOverride(request.aiDailyLimit());
		item.setUpdatedByEmail(adminEmail);
		userPlanOverrideRepository.save(item);
		return policyByEmail(user.getEmail());
	}

	public void requireFeature(EffectivePolicy policy, String featureCode, String featureLabel) {
		boolean allowed = switch (featureCode) {
			case "ai_insights" -> policy.aiInsightsEnabled();
			case "advanced_reports_custom_range", "advanced_reports_export_csv", "advanced_reports_export_pdf" -> policy.advancedReportsEnabled();
			case "family_sharing" -> policy.familySharingEnabled();
			default -> policy.effectivePlan() == UserPlan.PRO;
		};
		if (!allowed) {
			throw new ApiException(
				HttpStatus.PAYMENT_REQUIRED,
				"PLAN_UPGRADE_REQUIRED",
				featureLabel + " is unavailable on your current plan."
			);
		}
	}

	public String actorEmail(Authentication authentication) {
		AppUser user = requireUser(authentication);
		return user.getEmail();
	}

	private AppUser requireUser(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private PlanPolicyProperties.PlanDefaults defaultsFor(UserPlan plan) {
		if (plan == UserPlan.PRO) {
			return planPolicyProperties.pro();
		}
		return planPolicyProperties.free();
	}

	private String normalizeEmail(String email) {
		if (email == null || email.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Email is required");
		}
		return email.trim().toLowerCase(Locale.ROOT);
	}

	public record EffectivePolicy(
		UserPlan effectivePlan,
		boolean aiInsightsEnabled,
		boolean advancedReportsEnabled,
		boolean familySharingEnabled,
		int aiDailyLimit,
		int monthlyReportExports,
		int maxHouseholdMembers,
		int maxActiveReportSchedules,
		boolean hasOverride
	) {
	}
}
