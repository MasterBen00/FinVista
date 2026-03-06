package com.beniamin.finvista.recurring;

import com.beniamin.finvista.recurring.dto.RecurringRequest;
import com.beniamin.finvista.recurring.dto.RecurringResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recurring")
@RequiredArgsConstructor
public class RecurringController {
	private final RecurringService recurringService;

	@GetMapping
	public ResponseEntity<List<RecurringResponse>> list(Authentication authentication) {
		return ResponseEntity.ok(recurringService.list(authentication));
	}

	@PostMapping
	public ResponseEntity<RecurringResponse> create(Authentication authentication, @Valid @RequestBody RecurringRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(recurringService.create(authentication, request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<RecurringResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody RecurringRequest request
	) {
		return ResponseEntity.ok(recurringService.update(authentication, id, request));
	}

	@PostMapping("/run-due")
	public ResponseEntity<List<RecurringResponse>> runDue(Authentication authentication) {
		return ResponseEntity.ok(recurringService.runDueForUser(authentication));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
		recurringService.delete(authentication, id);
		return ResponseEntity.noContent().build();
	}
}
