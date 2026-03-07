package com.beniamin.finvista.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PushSubscriptionRequest(
	@NotBlank @Size(max = 5000) String endpoint,
	@NotBlank @Size(max = 255) String p256dh,
	@NotBlank @Size(max = 255) String auth
) {
}
