package com.beniamin.finvista.auth.security;

import com.beniamin.finvista.config.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.ApplicationContext;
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
	private final ApplicationContext applicationContext;
	private volatile boolean redisLookupDone;
	private volatile Object redisTemplate;

	public AuthRateLimitFilter(SecurityProperties securityProperties, ApplicationContext applicationContext) {
		this.securityProperties = securityProperties;
		this.applicationContext = applicationContext;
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
		String key = request.getRemoteAddr() + ":" + request.getRequestURI();
		int count = isRedisEnabled() ? incrementRedis(key, windowSeconds) : incrementMemory(key, windowSeconds);
		if (count > maxRequests) {
			response.setStatus(429);
			response.setContentType("application/problem+json");
			response.getWriter().write("""
				{"title":"Too Many Requests","status":429,"code":"RATE_LIMITED","message":"Too many auth requests. Try again soon."}
				""".trim());
			return;
		}

		filterChain.doFilter(request, response);
	}

	private int incrementRedis(String key, long windowSeconds) {
		Object template = resolveRedisTemplate();
		if (template == null) {
			return incrementMemory(key, windowSeconds);
		}
		String redisKey = redisKey(key);
		try {
			Method opsForValue = template.getClass().getMethod("opsForValue");
			Object valueOps = opsForValue.invoke(template);
			Method increment = valueOps.getClass().getMethod("increment", Object.class);
			Long count = (Long) increment.invoke(valueOps, redisKey);
			if (count != null && count == 1L) {
				Method expire = template.getClass().getMethod("expire", Object.class, Duration.class);
				expire.invoke(template, redisKey, Duration.ofSeconds(windowSeconds));
			}
			return count == null ? 1 : count.intValue();
		} catch (Exception ignored) {
			return incrementMemory(key, windowSeconds);
		}
	}

	private int incrementMemory(String key, long windowSeconds) {
		long now = Instant.now().getEpochSecond();
		CounterWindow window = buckets.computeIfAbsent(key, ignored -> new CounterWindow(now, new AtomicInteger(0)));
		synchronized (window) {
			if (now - window.windowStart >= windowSeconds) {
				window.windowStart = now;
				window.counter.set(0);
			}
			return window.counter.incrementAndGet();
		}
	}

	private boolean isRedisEnabled() {
		return securityProperties.rateLimit().auth().redisEnabled();
	}

	private String redisKey(String key) {
		String prefix = securityProperties.rateLimit().auth().redisPrefix();
		if (prefix == null || prefix.isBlank()) {
			return "finvista:rl:auth:" + key;
		}
		return prefix + ":" + key;
	}

	private Object resolveRedisTemplate() {
		if (redisLookupDone) {
			return redisTemplate;
		}
		synchronized (this) {
			if (redisLookupDone) {
				return redisTemplate;
			}
			try {
				Class<?> type = Class.forName("org.springframework.data.redis.core.StringRedisTemplate");
				redisTemplate = applicationContext.getBean(type);
			} catch (Exception ignored) {
				redisTemplate = null;
			}
			redisLookupDone = true;
			return redisTemplate;
		}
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
