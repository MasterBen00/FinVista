package com.beniamin.finvista.config;

import com.beniamin.finvista.ops.OpsProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityStartupValidator {
	private static final String DEFAULT_SECRET = "replace-with-a-64-char-secret-for-local-dev";
	private final SecurityProperties securityProperties;
	private final OpsProperties opsProperties;

	@PostConstruct
	void validate() {
		String env = opsProperties.environment() == null ? "" : opsProperties.environment().trim().toLowerCase();
		boolean productionLike = env.equals("prod") || env.equals("production");
		if (!productionLike) {
			return;
		}
		String jwtSecret = securityProperties.jwt().secret();
		if (jwtSecret == null || jwtSecret.isBlank() || DEFAULT_SECRET.equals(jwtSecret)) {
			throw new IllegalStateException("Production startup blocked: JWT secret is not configured securely.");
		}
		if (jwtSecret.length() < 48) {
			throw new IllegalStateException("Production startup blocked: JWT secret must be at least 48 chars.");
		}
		if (!securityProperties.jwt().cookieSecure()) {
			throw new IllegalStateException("Production startup blocked: app.security.jwt.cookie-secure must be true.");
		}
		log.info("Security production checks passed.");
	}
}
