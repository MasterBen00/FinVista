package com.beniamin.finvista.common;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

@Service
public class ExpiringMemoryCacheService {
	private final Map<String, Item> store = new ConcurrentHashMap<>();

	@SuppressWarnings("unchecked")
	public <T> T getOrCompute(String key, Duration ttl, Supplier<T> supplier) {
		Instant now = Instant.now();
		Item item = store.get(key);
		if (item != null && item.expiresAt().isAfter(now)) {
			return (T) item.value();
		}
		T value = supplier.get();
		store.put(key, new Item(value, now.plus(ttl)));
		return value;
	}

	public void evict(String key) {
		if (key == null || key.isBlank()) {
			return;
		}
		store.remove(key);
	}

	public void evictByPrefix(String prefix) {
		if (prefix == null || prefix.isBlank()) {
			return;
		}
		store.keySet().removeIf(key -> key.startsWith(prefix));
	}

	private record Item(Object value, Instant expiresAt) {
	}
}
