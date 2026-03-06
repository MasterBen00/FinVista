package com.beniamin.finvista.account;

import com.beniamin.finvista.account.dto.AccountRequest;
import com.beniamin.finvista.account.dto.AccountResponse;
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
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {
	private final AccountService accountService;

	@GetMapping
	public ResponseEntity<List<AccountResponse>> list(Authentication authentication) {
		return ResponseEntity.ok(accountService.list(authentication));
	}

	@PostMapping
	public ResponseEntity<AccountResponse> create(Authentication authentication, @Valid @RequestBody AccountRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(accountService.create(authentication, request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<AccountResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody AccountRequest request
	) {
		return ResponseEntity.ok(accountService.update(authentication, id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
		accountService.delete(authentication, id);
		return ResponseEntity.noContent().build();
	}
}
