package com.beniamin.finvista.household;

import com.beniamin.finvista.household.dto.HouseholdAddMemberRequest;
import com.beniamin.finvista.household.dto.HouseholdBudgetStatusResponse;
import com.beniamin.finvista.household.dto.HouseholdCreateRequest;
import com.beniamin.finvista.household.dto.HouseholdResponse;
import com.beniamin.finvista.household.dto.UpdateHouseholdMemberPermissionRequest;
import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.transaction.dto.TransactionPageResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/households")
@RequiredArgsConstructor
public class HouseholdController {
	private final HouseholdService householdService;
	private final HouseholdSharingService householdSharingService;

	@GetMapping
	public ResponseEntity<List<HouseholdResponse>> list(Authentication authentication) {
		return ResponseEntity.ok(householdService.list(authentication));
	}

	@PostMapping
	public ResponseEntity<HouseholdResponse> create(Authentication authentication, @Valid @RequestBody HouseholdCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(householdService.create(authentication, request));
	}

	@PostMapping("/{householdId}/members")
	public ResponseEntity<HouseholdResponse> addMember(
		Authentication authentication,
		@PathVariable UUID householdId,
		@Valid @RequestBody HouseholdAddMemberRequest request
	) {
		return ResponseEntity.ok(householdService.addMember(authentication, householdId, request));
	}

	@DeleteMapping("/{householdId}/members/{memberUserId}")
	public ResponseEntity<Void> removeMember(
		Authentication authentication,
		@PathVariable UUID householdId,
		@PathVariable UUID memberUserId
	) {
		householdService.removeMember(authentication, householdId, memberUserId);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/{householdId}/members/{memberUserId}/permissions")
	public ResponseEntity<HouseholdResponse> updatePermissions(
		Authentication authentication,
		@PathVariable UUID householdId,
		@PathVariable UUID memberUserId,
		@Valid @RequestBody UpdateHouseholdMemberPermissionRequest request
	) {
		return ResponseEntity.ok(householdService.updateMemberPermissions(authentication, householdId, memberUserId, request));
	}

	@GetMapping("/{householdId}/shared/transactions")
	public ResponseEntity<TransactionPageResponse> sharedTransactions(
		Authentication authentication,
		@PathVariable UUID householdId,
		@RequestParam(required = false) TransactionType type,
		@RequestParam(required = false) String category,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "15") int size
	) {
		return ResponseEntity.ok(
			householdSharingService.sharedTransactions(
				authentication,
				householdId,
				type,
				category,
				dateFrom,
				dateTo,
				month,
				year,
				search,
				page,
				size
			)
		);
	}

	@GetMapping("/{householdId}/shared/reports/summary")
	public ResponseEntity<ReportSummaryResponse> sharedReportSummary(
		Authentication authentication,
		@PathVariable UUID householdId,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(
			householdSharingService.sharedReportSummary(authentication, householdId, fromDate, toDate, month, year)
		);
	}

	@GetMapping("/{householdId}/shared/budgets/status")
	public ResponseEntity<List<HouseholdBudgetStatusResponse>> sharedBudgetStatus(
		Authentication authentication,
		@PathVariable UUID householdId,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(householdSharingService.sharedBudgetStatus(authentication, householdId, month, year));
	}
}
