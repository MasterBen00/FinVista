package com.beniamin.finvista.notification;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.notification.dto.NotificationEmailStubRequest;
import com.beniamin.finvista.notification.dto.NotificationResponse;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
	private final NotificationService notificationService;

	@GetMapping
	public ResponseEntity<List<NotificationResponse>> mine(Authentication authentication) {
		return ResponseEntity.ok(notificationService.myNotifications(authentication));
	}

	@PostMapping("/{id}/read")
	public ResponseEntity<Void> read(Authentication authentication, @PathVariable UUID id) {
		notificationService.markRead(authentication, id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/email-stub")
	public ResponseEntity<Void> emailStub(Authentication authentication, @Valid @RequestBody NotificationEmailStubRequest request) {
		notificationService.sendEmail(userId(authentication), request.toEmail(), request.subject(), request.body());
		return ResponseEntity.noContent().build();
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}
}
