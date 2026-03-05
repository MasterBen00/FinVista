package com.beniamin.finvista.auth.dto;

public record TokenRefreshRequest(
	String refreshToken
) {
}
