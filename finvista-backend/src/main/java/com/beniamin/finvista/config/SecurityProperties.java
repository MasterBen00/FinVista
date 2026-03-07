package com.beniamin.finvista.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
	String allowedOrigins,
	String allowedOriginPatterns,
	JwtProperties jwt,
	RateLimitProperties rateLimit
) {
	public record JwtProperties(
		String issuer,
		int accessTokenMinutes,
		int refreshTokenDays,
		int rememberMeRefreshTokenDays,
		String secret,
		boolean cookieSecure
	) {
	}

	public record RateLimitProperties(
		AuthRateLimitProperties auth
	) {
	}

	public record AuthRateLimitProperties(
		int windowSeconds,
		int maxRequests,
		boolean redisEnabled,
		String redisPrefix
	) {
	}
}
