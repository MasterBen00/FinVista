package com.beniamin.finvista.notification;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.notification.dto.NotificationEmailStubRequest;
import com.beniamin.finvista.notification.dto.NotificationPreferenceResponse;
import com.beniamin.finvista.notification.dto.NotificationResponse;
import com.beniamin.finvista.notification.dto.PushSubscriptionDeleteRequest;
import com.beniamin.finvista.notification.dto.PushSubscriptionRequest;
import com.beniamin.finvista.notification.dto.PushSubscriptionResponse;
import com.beniamin.finvista.notification.dto.UpdateNotificationPreferenceRequest;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
	private final NotificationService notificationService;

	@GetMapping
	public ResponseEntity<List<NotificationResponse>> mine(
		Authentication authentication,
		@RequestParam(required = false) NotificationType type,
		@RequestParam(required = false) Boolean unreadOnly
	) {
		return ResponseEntity.ok(notificationService.myNotifications(authentication, type, unreadOnly));
	}

	@GetMapping("/unread")
	public ResponseEntity<List<NotificationResponse>> unread(Authentication authentication) {
		return ResponseEntity.ok(notificationService.unread(authentication));
	}

	@PostMapping("/{id}/read")
	public ResponseEntity<Void> read(Authentication authentication, @PathVariable UUID id) {
		notificationService.markRead(authentication, id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/preferences")
	public ResponseEntity<NotificationPreferenceResponse> preference(Authentication authentication) {
		return ResponseEntity.ok(notificationService.preference(authentication));
	}

	@PutMapping("/preferences")
	public ResponseEntity<NotificationPreferenceResponse> updatePreference(
		Authentication authentication,
		@Valid @RequestBody UpdateNotificationPreferenceRequest request
	) {
		return ResponseEntity.ok(notificationService.updatePreference(authentication, request));
	}

	@PostMapping("/email/send")
	public ResponseEntity<Void> sendEmail(Authentication authentication, @Valid @RequestBody NotificationEmailStubRequest request) {
		notificationService.sendEmail(userId(authentication), request.toEmail(), request.subject(), request.body());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/email-stub")
	public ResponseEntity<Void> emailStub(Authentication authentication, @Valid @RequestBody NotificationEmailStubRequest request) {
		notificationService.sendEmail(userId(authentication), request.toEmail(), request.subject(), request.body());
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/push-subscriptions")
	public ResponseEntity<List<PushSubscriptionResponse>> pushSubscriptions(Authentication authentication) {
		return ResponseEntity.ok(notificationService.pushSubscriptions(authentication));
	}

	@PostMapping("/push-subscriptions")
	public ResponseEntity<PushSubscriptionResponse> subscribePush(
		Authentication authentication,
		@Valid @RequestBody PushSubscriptionRequest request,
		HttpServletRequest servletRequest
	) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(notificationService.subscribePush(authentication, request, servletRequest.getHeader("User-Agent")));
	}

	@DeleteMapping("/push-subscriptions")
	public ResponseEntity<Void> unsubscribePush(
		Authentication authentication,
		@Valid @RequestBody PushSubscriptionDeleteRequest request
	) {
		notificationService.unsubscribePush(authentication, request.endpoint());
		return ResponseEntity.noContent().build();
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}
}
