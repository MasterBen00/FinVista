package com.beniamin.finvista.budget;

import com.beniamin.finvista.budget.dto.BudgetRequest;
import com.beniamin.finvista.budget.dto.BudgetRecommendationResponse;
import com.beniamin.finvista.budget.dto.BudgetResponse;
import com.beniamin.finvista.budget.dto.BudgetStatusResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
public class BudgetController {
	private final BudgetService budgetService;

	@GetMapping
	public ResponseEntity<List<BudgetResponse>> list(
		Authentication authentication,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(budgetService.list(authentication, month, year));
	}

	@GetMapping("/status")
	public ResponseEntity<List<BudgetStatusResponse>> status(
		Authentication authentication,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(budgetService.status(authentication, month, year));
	}

	@GetMapping("/recommendations")
	public ResponseEntity<List<BudgetRecommendationResponse>> recommendations(Authentication authentication) {
		return ResponseEntity.ok(budgetService.recommendations(authentication));
	}

	@PostMapping("/check-alerts")
	public ResponseEntity<List<BudgetStatusResponse>> checkAlerts(
		Authentication authentication,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(budgetService.checkAlerts(authentication, month, year));
	}

	@PostMapping
	public ResponseEntity<BudgetResponse> create(Authentication authentication, @Valid @RequestBody BudgetRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(budgetService.create(authentication, request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<BudgetResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody BudgetRequest request
	) {
		return ResponseEntity.ok(budgetService.update(authentication, id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
		budgetService.delete(authentication, id);
		return ResponseEntity.noContent().build();
	}
}
