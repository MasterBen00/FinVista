package com.beniamin.finvista.transaction;

import com.beniamin.finvista.transaction.dto.CreateTransactionRequest;
import com.beniamin.finvista.transaction.dto.TransactionPageResponse;
import com.beniamin.finvista.transaction.dto.TransactionResponse;
import com.beniamin.finvista.transaction.dto.UpdateTransactionRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {
	private final TransactionService transactionService;

	@GetMapping
	public ResponseEntity<TransactionPageResponse> list(
		Authentication authentication,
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
		return ResponseEntity.ok(transactionService.list(authentication, type, category, dateFrom, dateTo, month, year, search, page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<TransactionResponse> get(Authentication authentication, @PathVariable UUID id) {
		return ResponseEntity.ok(transactionService.get(authentication, id));
	}

	@PostMapping
	public ResponseEntity<TransactionResponse> create(Authentication authentication, @Valid @RequestBody CreateTransactionRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.create(authentication, request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<TransactionResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody UpdateTransactionRequest request
	) {
		return ResponseEntity.ok(transactionService.update(authentication, id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
		transactionService.delete(authentication, id);
		return ResponseEntity.noContent().build();
	}
}
