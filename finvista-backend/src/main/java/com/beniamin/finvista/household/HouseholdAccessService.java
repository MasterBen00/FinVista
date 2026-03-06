package com.beniamin.finvista.household;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HouseholdAccessService {
	private final HouseholdRepository householdRepository;
	private final HouseholdMemberRepository householdMemberRepository;

	@Transactional(readOnly = true)
	public Household ensureMember(Authentication authentication, UUID householdId) {
		ensureMembership(authentication, householdId);
		return householdRepository.findById(householdId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOUSEHOLD_NOT_FOUND", "Household not found"));
	}

	@Transactional(readOnly = true)
	public void ensureCanViewTransactions(Authentication authentication, UUID householdId) {
		HouseholdMember member = ensureMembership(authentication, householdId);
		if (member.getRole() != HouseholdRole.OWNER && !member.isCanViewTransactions()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "HOUSEHOLD_PERMISSION_DENIED", "No permission to view shared transactions");
		}
	}

	@Transactional(readOnly = true)
	public void ensureCanViewReports(Authentication authentication, UUID householdId) {
		HouseholdMember member = ensureMembership(authentication, householdId);
		if (member.getRole() != HouseholdRole.OWNER && !member.isCanViewReports()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "HOUSEHOLD_PERMISSION_DENIED", "No permission to view shared reports");
		}
	}

	@Transactional(readOnly = true)
	public void ensureCanViewBudgets(Authentication authentication, UUID householdId) {
		HouseholdMember member = ensureMembership(authentication, householdId);
		if (member.getRole() != HouseholdRole.OWNER && !member.isCanViewBudgets()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "HOUSEHOLD_PERMISSION_DENIED", "No permission to view shared budgets");
		}
	}

	@Transactional(readOnly = true)
	public Household ensureOwner(Authentication authentication, UUID householdId) {
		UUID ownerId = userId(authentication);
		return householdRepository.findByIdAndOwnerUser_Id(householdId, ownerId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HOUSEHOLD_NOT_FOUND", "Household not found"));
	}

	@Transactional(readOnly = true)
	public List<UUID> memberUserIds(UUID householdId) {
		return householdMemberRepository.findByHousehold_IdOrderByCreatedAtAsc(householdId)
			.stream().map(member -> member.getUser().getId()).distinct().toList();
	}

	private HouseholdMember ensureMembership(Authentication authentication, UUID householdId) {
		UUID userId = userId(authentication);
		return householdMemberRepository.findByHousehold_IdAndUser_Id(householdId, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "HOUSEHOLD_ACCESS_DENIED", "Not a member of this household"));
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}
}
