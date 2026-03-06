package com.beniamin.finvista.notification;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.EmailTemplateService;
import com.beniamin.finvista.notification.dto.NotificationResponse;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {
	private final AppNotificationRepository appNotificationRepository;
	private final AppUserRepository appUserRepository;
	private final EmailService emailService;
	private final EmailTemplateService emailTemplateService;

	@Transactional(readOnly = true)
	public List<NotificationResponse> myNotifications(Authentication authentication) {
		UUID userId = userId(authentication);
		return appNotificationRepository.findTop100ByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
	}

	@Transactional
	public void markRead(Authentication authentication, UUID notificationId) {
		UUID userId = userId(authentication);
		AppNotification notification = appNotificationRepository.findByIdAndUser_Id(notificationId, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Notification not found"));
		notification.setReadAt(Instant.now());
		appNotificationRepository.save(notification);
	}

	@Transactional
	public void push(UUID userId, NotificationType type, String title, String message) {
		AppUser user = appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		AppNotification item = new AppNotification();
		item.setUser(user);
		item.setType(type);
		item.setTitle(title);
		item.setMessage(message);
		appNotificationRepository.save(item);
	}

	@Transactional
	public void sendEmail(UUID userId, String toEmail, String subject, String body) {
		AppUser sender = appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		String renderedBody = emailTemplateService.notificationText(sender.getFullName(), subject, body);
		emailService.send(toEmail, subject, renderedBody);
		push(userId, NotificationType.EMAIL, "Email sent", "To " + toEmail + " | " + subject);
	}

	private NotificationResponse toResponse(AppNotification item) {
		return new NotificationResponse(
			item.getId(),
			item.getType(),
			item.getTitle(),
			item.getMessage(),
			item.getReadAt(),
			item.getCreatedAt()
		);
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}
}
