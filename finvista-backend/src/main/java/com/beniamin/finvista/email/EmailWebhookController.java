package com.beniamin.finvista.email;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
public class EmailWebhookController {
	private final EmailService emailService;

	@PostMapping("/webhook/{provider}")
	public ResponseEntity<Void> webhook(
		@PathVariable String provider,
		@RequestBody(required = false) String payload,
		@RequestHeader Map<String, String> headers
	) {
		emailService.processWebhook(provider, payload, headers);
		return ResponseEntity.noContent().build();
	}
}
