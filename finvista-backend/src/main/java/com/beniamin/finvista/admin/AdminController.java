package com.beniamin.finvista.admin;

import com.beniamin.finvista.admin.dto.AdminOverviewResponse;
import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.admin.dto.AdminRuntimeConfigResponse;
import com.beniamin.finvista.admin.dto.AdminUserItemResponse;
import com.beniamin.finvista.admin.dto.AuditLogItemResponse;
import com.beniamin.finvista.admin.dto.EmailDeliveryItemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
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

	@GetMapping("/audit-logs")
	public ResponseEntity<AdminPageResponse<AuditLogItemResponse>> auditLogs(
		Authentication authentication,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(adminService.auditLogs(page, size));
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
	public ResponseEntity<byte[]> exportAuditLogsCsv(Authentication authentication) {
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=finvista-audit-logs.csv")
			.contentType(new MediaType("text", "csv"))
			.body(adminService.auditLogsCsv());
	}
}
