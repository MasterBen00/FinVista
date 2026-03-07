package com.beniamin.finvista.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PushSubscriptionDeleteRequest(
	@NotBlank @Size(max = 5000) String endpoint
) {
}
