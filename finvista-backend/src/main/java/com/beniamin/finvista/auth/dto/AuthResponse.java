package com.beniamin.finvista.auth.dto;

import java.time.Instant;

public record AuthResponse(
	UserProfileResponse user,
	Instant accessTokenExpiresAt
) {
}
