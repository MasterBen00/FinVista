package com.beniamin.finvista.support;

import com.beniamin.finvista.support.dto.AddSupportTicketMessageRequest;
import com.beniamin.finvista.support.dto.CreateSupportTicketRequest;
import com.beniamin.finvista.support.dto.SupportTicketResponse;
import com.beniamin.finvista.support.dto.SupportTicketSatisfactionRequest;
import com.beniamin.finvista.admin.dto.AdminPageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support")
@RequiredArgsConstructor
public class SupportController {
	private final SupportTicketService supportTicketService;

	@PostMapping("/tickets")
	public ResponseEntity<SupportTicketResponse> create(
		Authentication authentication,
		@Valid @RequestBody CreateSupportTicketRequest request
	) {
		return ResponseEntity.status(HttpStatus.CREATED).body(supportTicketService.create(authentication, request));
	}

	@GetMapping("/tickets")
	public ResponseEntity<AdminPageResponse<SupportTicketResponse>> mine(
		Authentication authentication,
		@org.springframework.web.bind.annotation.RequestParam(required = false) SupportTicketStatus status,
		@org.springframework.web.bind.annotation.RequestParam(required = false) String search,
		@org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
		@org.springframework.web.bind.annotation.RequestParam(defaultValue = "10") int size
	) {
		return ResponseEntity.ok(supportTicketService.minePage(authentication, status, search, page, size));
	}

	@PostMapping("/tickets/{id}/messages")
	public ResponseEntity<SupportTicketResponse> addMessage(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody AddSupportTicketMessageRequest request
	) {
		return ResponseEntity.ok(supportTicketService.addUserMessage(authentication, id, request));
	}

	@PostMapping("/tickets/{id}/satisfaction")
	public ResponseEntity<SupportTicketResponse> submitSatisfaction(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody SupportTicketSatisfactionRequest request
	) {
		return ResponseEntity.ok(supportTicketService.submitSatisfaction(authentication, id, request));
	}
}
