package com.beniamin.finvista.household;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.household.dto.HouseholdAddMemberRequest;
import com.beniamin.finvista.household.dto.HouseholdCreateRequest;
import com.beniamin.finvista.household.dto.HouseholdMemberResponse;
import com.beniamin.finvista.household.dto.HouseholdResponse;
import com.beniamin.finvista.household.dto.UpdateHouseholdMemberPermissionRequest;
import com.beniamin.finvista.plan.PlanPolicyService;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.PlanAccessService;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HouseholdService {
	private final HouseholdRepository householdRepository;
	private final HouseholdMemberRepository householdMemberRepository;
	private final AppUserRepository appUserRepository;
	private final PlanAccessService planAccessService;
	private final PlanPolicyService planPolicyService;
	private final HouseholdAccessService householdAccessService;
	private final AuditService auditService;

	@Transactional(readOnly = true)
	public List<HouseholdResponse> list(Authentication authentication) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		UUID userId = userId(authentication);
		List<UUID> householdIds = householdMemberRepository.findByUser_IdOrderByCreatedAtDesc(userId)
			.stream().map(item -> item.getHousehold().getId()).distinct().toList();
		return householdIds.stream().map(this::toResponse).toList();
	}

	@Transactional
	public HouseholdResponse create(Authentication authentication, HouseholdCreateRequest request) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		AppUser user = user(authentication);
		Household household = new Household();
		household.setName(request.name().trim());
		household.setOwnerUser(user);
		Household saved = householdRepository.save(household);
		HouseholdMember owner = new HouseholdMember();
		owner.setHousehold(saved);
		owner.setUser(user);
		owner.setRole(HouseholdRole.OWNER);
		owner.setCanViewTransactions(true);
		owner.setCanViewReports(true);
		owner.setCanViewBudgets(true);
		householdMemberRepository.save(owner);
		auditService.log(
			user.getId(),
			user.getEmail(),
			"HOUSEHOLD_CREATED",
			"HOUSEHOLD",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Household created",
			Map.of("name", saved.getName())
		);
		return toResponse(saved.getId());
	}

	@Transactional
	public HouseholdResponse addMember(Authentication authentication, UUID householdId, HouseholdAddMemberRequest request) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		Household household = householdAccessService.ensureOwner(authentication, householdId);
		var policy = planPolicyService.effectivePolicy(household.getOwnerUser());
		long memberCount = householdMemberRepository.countByHousehold_Id(household.getId());
		if (memberCount >= policy.maxHouseholdMembers()) {
			throw new ApiException(
				HttpStatus.PAYMENT_REQUIRED,
				"PLAN_LIMIT_REACHED",
				"Household member limit reached for your current plan."
			);
		}
		AppUser target = appUserRepository.findByEmailIgnoreCase(request.email().trim().toLowerCase(Locale.ROOT))
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User with email not found"));
		householdMemberRepository.findByHousehold_IdAndUser_Id(household.getId(), target.getId()).ifPresent(existing -> {
			throw new ApiException(HttpStatus.CONFLICT, "MEMBER_EXISTS", "Member already in household");
		});
		HouseholdMember member = new HouseholdMember();
		member.setHousehold(household);
		member.setUser(target);
		member.setRole(HouseholdRole.MEMBER);
		member.setCanViewTransactions(true);
		member.setCanViewReports(true);
		member.setCanViewBudgets(true);
		householdMemberRepository.save(member);
		AppUser actor = user(authentication);
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"HOUSEHOLD_MEMBER_ADDED",
			"HOUSEHOLD",
			household.getId().toString(),
			AuditStatus.SUCCESS,
			"Member added",
			Map.of("memberEmail", target.getEmail())
		);
		return toResponse(household.getId());
	}

	@Transactional
	public void removeMember(Authentication authentication, UUID householdId, UUID memberUserId) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		householdAccessService.ensureOwner(authentication, householdId);
		HouseholdMember member = householdMemberRepository.findByHousehold_IdAndUser_Id(householdId, memberUserId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Member not found"));
		if (member.getRole() == HouseholdRole.OWNER) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Owner cannot be removed");
		}
		householdMemberRepository.delete(member);
		AppUser actor = user(authentication);
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"HOUSEHOLD_MEMBER_REMOVED",
			"HOUSEHOLD",
			householdId.toString(),
			AuditStatus.SUCCESS,
			"Member removed",
			Map.of("memberUserId", memberUserId.toString())
		);
	}

	@Transactional
	public HouseholdResponse updateMemberPermissions(
		Authentication authentication,
		UUID householdId,
		UUID memberUserId,
		UpdateHouseholdMemberPermissionRequest request
	) {
		planAccessService.requirePro(authentication, "family_sharing", "Family sharing");
		householdAccessService.ensureOwner(authentication, householdId);
		HouseholdMember member = householdMemberRepository.findByHousehold_IdAndUser_Id(householdId, memberUserId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Member not found"));
		if (member.getRole() == HouseholdRole.OWNER) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Owner permissions cannot be modified");
		}
		member.setCanViewTransactions(request.canViewTransactions());
		member.setCanViewReports(request.canViewReports());
		member.setCanViewBudgets(request.canViewBudgets());
		householdMemberRepository.save(member);
		AppUser actor = user(authentication);
		auditService.log(
			actor.getId(),
			actor.getEmail(),
			"HOUSEHOLD_MEMBER_PERMISSIONS_UPDATED",
			"HOUSEHOLD",
			householdId.toString(),
			AuditStatus.SUCCESS,
			"Member permissions updated",
			Map.of(
				"memberUserId", memberUserId.toString(),
				"canViewTransactions", request.canViewTransactions(),
				"canViewReports", request.canViewReports(),
				"canViewBudgets", request.canViewBudgets()
			)
		);
		return toResponse(householdId);
	}

	private HouseholdResponse toResponse(UUID householdId) {
		Household household = householdRepository.findById(householdId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOUSEHOLD_NOT_FOUND", "Household not found"));
		List<HouseholdMemberResponse> members = householdMemberRepository.findByHousehold_IdOrderByCreatedAtAsc(householdId).stream()
			.map(member -> new HouseholdMemberResponse(
				member.getUser().getId(),
				member.getUser().getEmail(),
				member.getUser().getFullName(),
				member.getRole(),
				member.isCanViewTransactions(),
				member.isCanViewReports(),
				member.isCanViewBudgets(),
				member.getCreatedAt()
			))
			.toList();
		return new HouseholdResponse(
			household.getId(),
			household.getName(),
			household.getOwnerUser().getId(),
			household.getCreatedAt(),
			members
		);
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}

	private AppUser user(Authentication authentication) {
		UUID userId = userId(authentication);
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}
}
