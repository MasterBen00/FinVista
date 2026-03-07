package com.beniamin.finvista.support;

import com.beniamin.finvista.support.dto.AddSupportTicketMessageRequest;
import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.support.dto.AdminSupportTicketResponse;
import com.beniamin.finvista.support.dto.UpdateSupportTicketRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/support-tickets")
@RequiredArgsConstructor
public class AdminSupportController {
	private final SupportTicketService supportTicketService;

	@GetMapping
	public ResponseEntity<AdminPageResponse<AdminSupportTicketResponse>> list(
		Authentication authentication,
		@RequestParam(required = false) SupportTicketStatus status,
		@RequestParam(required = false) SupportTicketPriority priority,
		@RequestParam(required = false) String assignedEmail,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		return ResponseEntity.ok(supportTicketService.adminList(status, priority, assignedEmail, search, page, size));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminSupportTicketResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody UpdateSupportTicketRequest request
	) {
		return ResponseEntity.ok(supportTicketService.adminUpdate(authentication, id, request));
	}

	@PostMapping("/{id}/messages")
	public ResponseEntity<AdminSupportTicketResponse> addMessage(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody AddSupportTicketMessageRequest request
	) {
		return ResponseEntity.ok(supportTicketService.addAdminMessage(authentication, id, request));
	}
}
