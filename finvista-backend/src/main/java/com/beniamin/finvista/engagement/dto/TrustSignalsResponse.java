package com.beniamin.finvista.engagement.dto;

public record TrustSignalsResponse(
	boolean jwtCookiesHttpOnly,
	boolean refreshSessionTracking,
	boolean accountSoftDeleteEnabled,
	long activeSessionCount,
	String privacyMessageEn,
	String privacyMessageBn
) {
}
