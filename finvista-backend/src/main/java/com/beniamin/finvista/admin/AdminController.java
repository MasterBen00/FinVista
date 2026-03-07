package com.beniamin.finvista.admin;

import com.beniamin.finvista.admin.dto.AdminOverviewResponse;
import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.admin.dto.AdminRuntimeConfigResponse;
import com.beniamin.finvista.admin.dto.AdminUser360Response;
import com.beniamin.finvista.admin.dto.AdminSuspendUserRequest;
import com.beniamin.finvista.admin.dto.AdminUpdateUserPlanRequest;
import com.beniamin.finvista.admin.dto.AdminUpdateUserRoleRequest;
import com.beniamin.finvista.admin.dto.AdminUserDetailResponse;
import com.beniamin.finvista.admin.dto.AdminUserItemResponse;
import com.beniamin.finvista.admin.dto.AuditLogItemResponse;
import com.beniamin.finvista.admin.dto.EmailDeliveryItemResponse;
import com.beniamin.finvista.analytics.dto.AdminAnalyticsOverviewResponse;
import com.beniamin.finvista.audit.AuditStatus;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
	private final AdminService adminService;

	@GetMapping("/overview")
	public ResponseEntity<AdminOverviewResponse> overview(Authentication authentication) {
		return ResponseEntity.ok(adminService.overview());
	}

	@GetMapping("/users")
	public ResponseEntity<AdminPageResponse<AdminUserItemResponse>> users(
		Authentication authentication,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(adminService.users(search, page, size));
	}

	@GetMapping("/users/{id}")
	public ResponseEntity<AdminUserDetailResponse> userDetail(Authentication authentication, @PathVariable UUID id) {
		return ResponseEntity.ok(adminService.userDetail(id));
	}

	@GetMapping("/users/{id}/overview")
	public ResponseEntity<AdminUser360Response> user360(
		Authentication authentication,
		@PathVariable UUID id,
		@RequestParam String purpose
	) {
		return ResponseEntity.ok(adminService.user360(authentication, id, purpose));
	}

	@PostMapping("/users/{id}/suspend")
	public ResponseEntity<AdminUserDetailResponse> suspendUser(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody AdminSuspendUserRequest request
	) {
		return ResponseEntity.ok(adminService.suspendUser(authentication, id, request));
	}

	@PostMapping("/users/{id}/reactivate")
	public ResponseEntity<AdminUserDetailResponse> reactivateUser(Authentication authentication, @PathVariable UUID id) {
		return ResponseEntity.ok(adminService.reactivateUser(authentication, id));
	}

	@PostMapping("/users/{id}/revoke-sessions")
	public ResponseEntity<AdminUserDetailResponse> revokeUserSessions(Authentication authentication, @PathVariable UUID id) {
		return ResponseEntity.ok(adminService.revokeAllSessions(authentication, id));
	}

	@PutMapping("/users/{id}/role")
	public ResponseEntity<AdminUserDetailResponse> updateUserRole(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody AdminUpdateUserRoleRequest request
	) {
		return ResponseEntity.ok(adminService.updateUserRole(authentication, id, request));
	}

	@PutMapping("/users/{id}/plan")
	public ResponseEntity<AdminUserDetailResponse> updateUserPlan(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody AdminUpdateUserPlanRequest request
	) {
		return ResponseEntity.ok(adminService.updateUserPlan(authentication, id, request));
	}

	@GetMapping("/audit-logs")
	public ResponseEntity<AdminPageResponse<AuditLogItemResponse>> auditLogs(
		Authentication authentication,
		@RequestParam(required = false) AuditStatus status,
		@RequestParam(required = false) String action,
		@RequestParam(required = false) String actorEmail,
		@RequestParam(required = false) String search,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(adminService.auditLogs(status, action, actorEmail, search, fromDate, toDate, page, size));
	}

	@GetMapping("/email-deliveries")
	public ResponseEntity<AdminPageResponse<EmailDeliveryItemResponse>> emailDeliveries(
		Authentication authentication,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(adminService.emailDeliveries(page, size));
	}

	@GetMapping("/runtime-config")
	public ResponseEntity<AdminRuntimeConfigResponse> runtimeConfig(Authentication authentication) {
		return ResponseEntity.ok(adminService.runtimeConfig());
	}

	@GetMapping(value = "/audit-logs/export.csv", produces = "text/csv")
	public ResponseEntity<byte[]> exportAuditLogsCsv(
		Authentication authentication,
		@RequestParam(required = false) AuditStatus status,
		@RequestParam(required = false) String action,
		@RequestParam(required = false) String actorEmail,
		@RequestParam(required = false) String search,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
	) {
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=finvista-audit-logs.csv")
			.contentType(new MediaType("text", "csv"))
			.body(adminService.auditLogsCsv(status, action, actorEmail, search, fromDate, toDate));
	}

	@GetMapping("/analytics/overview")
	public ResponseEntity<AdminAnalyticsOverviewResponse> analyticsOverview(
		Authentication authentication,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
	) {
		return ResponseEntity.ok(adminService.analyticsOverview(fromDate, toDate));
	}

	@GetMapping("/user-360-access-logs")
	public ResponseEntity<AdminPageResponse<AuditLogItemResponse>> user360AccessLogs(
		Authentication authentication,
		@RequestParam(required = false) String actorEmail,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(adminService.user360AccessLogs(actorEmail, page, size));
	}
}
