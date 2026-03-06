package com.beniamin.finvista.notification.dto;

import com.beniamin.finvista.notification.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
	UUID id,
	NotificationType type,
	String title,
	String message,
	Instant readAt,
	Instant createdAt
) {
}
