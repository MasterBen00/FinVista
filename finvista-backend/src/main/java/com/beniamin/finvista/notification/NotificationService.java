package com.beniamin.finvista.notification;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.EmailTemplateService;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import com.beniamin.finvista.notification.dto.NotificationPreferenceResponse;
import com.beniamin.finvista.notification.dto.NotificationResponse;
import com.beniamin.finvista.notification.dto.PushSubscriptionRequest;
import com.beniamin.finvista.notification.dto.PushSubscriptionResponse;
import com.beniamin.finvista.notification.dto.UpdateNotificationPreferenceRequest;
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
	private final NotificationPreferenceRepository notificationPreferenceRepository;
	private final NotificationPushSubscriptionRepository notificationPushSubscriptionRepository;
	private final AppUserRepository appUserRepository;
	private final EmailService emailService;
	private final EmailTemplateService emailTemplateService;

	@Transactional(readOnly = true)
	public List<NotificationResponse> myNotifications(Authentication authentication, NotificationType type, Boolean unreadOnly) {
		UUID userId = userId(authentication);
		return appNotificationRepository.findTop100ByUser_IdOrderByCreatedAtDesc(userId)
			.stream()
			.filter(item -> type == null || item.getType() == type)
			.filter(item -> unreadOnly == null || !unreadOnly || item.getReadAt() == null)
			.map(this::toResponse)
			.toList();
	}

	@Transactional(readOnly = true)
	public List<NotificationResponse> unread(Authentication authentication) {
		return myNotifications(authentication, null, true)
			.stream()
			.limit(20)
			.toList();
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

		NotificationPreference preference = preferenceFor(user);
		if (shouldSendEmail(type, preference)) {
			String subject = "FinVista: " + title;
			String text = emailTemplateService.notificationText(user.getFullName(), title, message, user.getLanguage());
			String html = emailTemplateService.notificationHtml(user.getFullName(), title, message);
			emailService.send(new EmailSendRequest(
				user.getId(),
				user.getEmail(),
				subject,
				text,
				html,
				"notification_" + type.name().toLowerCase(),
				user.getLanguage()
			));
		}
	}

	@Transactional
	public void sendEmail(UUID userId, String toEmail, String subject, String body) {
		AppUser sender = appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		String renderedBody = emailTemplateService.notificationText(sender.getFullName(), subject, body, sender.getLanguage());
		String renderedHtml = emailTemplateService.notificationHtml(sender.getFullName(), subject, body);
		emailService.send(new EmailSendRequest(
			sender.getId(),
			toEmail,
			subject,
			renderedBody,
			renderedHtml,
			"manual_notification",
			sender.getLanguage()
		));
		push(userId, NotificationType.EMAIL, "Email sent", "To " + toEmail + " | " + subject);
	}

	@Transactional(readOnly = true)
	public NotificationPreferenceResponse preference(Authentication authentication) {
		AppUser user = user(authentication);
		NotificationPreference item = preferenceFor(user);
		return toResponse(item);
	}

	@Transactional
	public NotificationPreferenceResponse updatePreference(Authentication authentication, UpdateNotificationPreferenceRequest request) {
		AppUser user = user(authentication);
		NotificationPreference item = preferenceFor(user);
		item.setBudgetAlertEmail(request.budgetAlertEmail());
		item.setSavingsGoalEmail(request.savingsGoalEmail());
		item.setRecurringEmail(request.recurringEmail());
		item.setSystemEmail(request.systemEmail());
		return toResponse(notificationPreferenceRepository.save(item));
	}

	@Transactional(readOnly = true)
	public List<PushSubscriptionResponse> pushSubscriptions(Authentication authentication) {
		UUID userId = userId(authentication);
		return notificationPushSubscriptionRepository.findByUser_IdAndActiveTrueOrderByCreatedAtDesc(userId)
			.stream()
			.map(this::toResponse)
			.toList();
	}

	@Transactional
	public PushSubscriptionResponse subscribePush(Authentication authentication, PushSubscriptionRequest request, String userAgent) {
		AppUser user = user(authentication);
		String endpoint = request.endpoint().trim();
		NotificationPushSubscription item = notificationPushSubscriptionRepository.findByUser_IdAndEndpoint(user.getId(), endpoint)
			.orElseGet(() -> {
				NotificationPushSubscription created = new NotificationPushSubscription();
				created.setUser(user);
				created.setEndpoint(endpoint);
				return created;
			});
		item.setP256dhKey(request.p256dh().trim());
		item.setAuthKey(request.auth().trim());
		item.setUserAgent(trimOrNull(userAgent));
		item.setActive(true);
		return toResponse(notificationPushSubscriptionRepository.save(item));
	}

	@Transactional
	public void unsubscribePush(Authentication authentication, String endpoint) {
		UUID userId = userId(authentication);
		notificationPushSubscriptionRepository.findByUser_IdAndEndpoint(userId, endpoint.trim()).ifPresent(item -> {
			item.setActive(false);
			notificationPushSubscriptionRepository.save(item);
		});
	}

	private NotificationPreference preferenceFor(AppUser user) {
		return notificationPreferenceRepository.findByUser_Id(user.getId()).orElseGet(() -> {
			NotificationPreference created = new NotificationPreference();
			created.setUser(user);
			created.setBudgetAlertEmail(false);
			created.setSavingsGoalEmail(false);
			created.setRecurringEmail(false);
			created.setSystemEmail(false);
			return notificationPreferenceRepository.save(created);
		});
	}

	private boolean shouldSendEmail(NotificationType type, NotificationPreference preference) {
		return switch (type) {
			case BUDGET_ALERT -> preference.isBudgetAlertEmail();
			case SAVINGS_GOAL -> preference.isSavingsGoalEmail();
			case RECURRING_APPLIED -> preference.isRecurringEmail();
			case SYSTEM, EMAIL -> preference.isSystemEmail();
		};
	}

	private NotificationPreferenceResponse toResponse(NotificationPreference item) {
		return new NotificationPreferenceResponse(
			item.isBudgetAlertEmail(),
			item.isSavingsGoalEmail(),
			item.isRecurringEmail(),
			item.isSystemEmail()
		);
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

	private PushSubscriptionResponse toResponse(NotificationPushSubscription item) {
		return new PushSubscriptionResponse(
			item.getId(),
			item.getEndpoint(),
			item.isActive(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}

	private String trimOrNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}

	private AppUser user(Authentication authentication) {
		return appUserRepository.findById(userId(authentication))
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}
}
