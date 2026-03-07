package com.beniamin.finvista.ops;

import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.ops.dto.ClientErrorEventRequest;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class OpsErrorTrackingService {
	private final AuditService auditService;
	private final OpsAlertService opsAlertService;
	private final OpsProperties opsProperties;
	private final ConcurrentHashMap<String, CounterWindow> errorWindows = new ConcurrentHashMap<>();

	public OpsErrorTrackingService(AuditService auditService, OpsAlertService opsAlertService, OpsProperties opsProperties) {
		this.auditService = auditService;
		this.opsAlertService = opsAlertService;
		this.opsProperties = opsProperties;
	}

	public void trackClientError(Authentication authentication, ClientErrorEventRequest request) {
		UserPrincipal principal = requirePrincipal(authentication);
		String level = normalizeLevel(request.level());
		auditService.log(
			principal.id(),
			principal.email(),
			"CLIENT_ERROR_REPORTED",
			"FRONTEND",
			null,
			AuditStatus.FAILED,
			request.message(),
			Map.of(
				"level", level,
				"url", safe(request.url()),
				"userAgent", safe(request.userAgent()),
				"stack", safe(request.stack()),
				"environment", safe(opsProperties.environment()),
				"release", safe(opsProperties.release())
			)
		);
		maybeAlertOnErrorBurst(request, principal, level);
		if ("fatal".equalsIgnoreCase(level)) {
			opsAlertService.send(
				"Fatal client error",
				"User " + principal.email() + " reported fatal UI error at " + safe(request.url()) + ": " + request.message()
					+ " | env=" + safe(opsProperties.environment())
					+ " | release=" + safe(opsProperties.release())
			);
		}
	}

	private void maybeAlertOnErrorBurst(ClientErrorEventRequest request, UserPrincipal principal, String level) {
		int threshold = Math.max(2, opsProperties.clientErrorAlertThreshold());
		int windowMinutes = Math.max(1, opsProperties.clientErrorAlertWindowMinutes());
		long now = Instant.now().getEpochSecond();
		long windowSeconds = windowMinutes * 60L;
		String key = normalizeLevel(level) + "|" + safe(request.url()) + "|" + safe(request.message());
		CounterWindow bucket = errorWindows.computeIfAbsent(key, ignored -> new CounterWindow(now, new AtomicInteger(0)));
		synchronized (bucket) {
			if (now - bucket.windowStart >= windowSeconds) {
				bucket.windowStart = now;
				bucket.counter.set(0);
			}
			int count = bucket.counter.incrementAndGet();
			if (count == threshold) {
				opsAlertService.send(
					"Client error burst detected",
					"Level=" + level
						+ ", count=" + count
						+ " in " + windowMinutes + "m"
						+ ", url=" + safe(request.url())
						+ ", message=" + request.message()
						+ ", user=" + principal.email()
						+ ", env=" + safe(opsProperties.environment())
						+ ", release=" + safe(opsProperties.release())
				);
			}
		}
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}

	private String normalizeLevel(String level) {
		if (level == null || level.isBlank()) {
			return "error";
		}
		return level.trim().toLowerCase();
	}

	private String safe(String value) {
		return value == null ? "" : value;
	}

	private static final class CounterWindow {
		private volatile long windowStart;
		private final AtomicInteger counter;

		private CounterWindow(long windowStart, AtomicInteger counter) {
			this.windowStart = windowStart;
			this.counter = counter;
		}
	}
}
