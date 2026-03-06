package com.beniamin.finvista.auth.security;

import com.beniamin.finvista.config.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {
	private static final Set<String> PROTECTED_PATHS = Set.of(
		"/api/auth/login",
		"/api/auth/register",
		"/api/auth/refresh",
		"/api/auth/password-reset/request",
		"/api/auth/password-reset/confirm"
	);

	private final ConcurrentHashMap<String, CounterWindow> buckets = new ConcurrentHashMap<>();
	private final SecurityProperties securityProperties;

	public AuthRateLimitFilter(SecurityProperties securityProperties) {
		this.securityProperties = securityProperties;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
		throws ServletException, IOException {
		if (!PROTECTED_PATHS.contains(request.getRequestURI())) {
			filterChain.doFilter(request, response);
			return;
		}

		int maxRequests = securityProperties.rateLimit().auth().maxRequests();
		long windowSeconds = securityProperties.rateLimit().auth().windowSeconds();
		long now = Instant.now().getEpochSecond();
		String key = request.getRemoteAddr() + ":" + request.getRequestURI();
		CounterWindow window = buckets.computeIfAbsent(key, ignored -> new CounterWindow(now, new AtomicInteger(0)));

		synchronized (window) {
			if (now - window.windowStart >= windowSeconds) {
				window.windowStart = now;
				window.counter.set(0);
			}

			int count = window.counter.incrementAndGet();
			if (count > maxRequests) {
				response.setStatus(429);
				response.setContentType("application/problem+json");
				response.getWriter().write("""
					{"title":"Too Many Requests","status":429,"code":"RATE_LIMITED","message":"Too many auth requests. Try again soon."}
					""".trim());
				return;
			}
		}

		filterChain.doFilter(request, response);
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
