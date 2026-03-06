package com.beniamin.finvista.goal;

import com.beniamin.finvista.goal.dto.SavingsContributionRequest;
import com.beniamin.finvista.goal.dto.SavingsGoalRequest;
import com.beniamin.finvista.goal.dto.SavingsGoalResponse;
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
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class SavingsGoalController {
	private final SavingsGoalService savingsGoalService;

	@GetMapping
	public ResponseEntity<List<SavingsGoalResponse>> list(Authentication authentication) {
		return ResponseEntity.ok(savingsGoalService.list(authentication));
	}

	@PostMapping
	public ResponseEntity<SavingsGoalResponse> create(Authentication authentication, @Valid @RequestBody SavingsGoalRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(savingsGoalService.create(authentication, request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<SavingsGoalResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody SavingsGoalRequest request
	) {
		return ResponseEntity.ok(savingsGoalService.update(authentication, id, request));
	}

	@PostMapping("/{id}/contribute")
	public ResponseEntity<SavingsGoalResponse> contribute(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody SavingsContributionRequest request
	) {
		return ResponseEntity.ok(savingsGoalService.contribute(authentication, id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
		savingsGoalService.delete(authentication, id);
		return ResponseEntity.noContent().build();
	}
}
