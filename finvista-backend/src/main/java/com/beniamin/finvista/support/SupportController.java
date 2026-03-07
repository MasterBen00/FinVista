package com.beniamin.finvista.support;

import com.beniamin.finvista.support.dto.CreateSupportTicketRequest;
import com.beniamin.finvista.support.dto.SupportTicketResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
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
	public ResponseEntity<List<SupportTicketResponse>> mine(Authentication authentication) {
		return ResponseEntity.ok(supportTicketService.mine(authentication));
	}
}
