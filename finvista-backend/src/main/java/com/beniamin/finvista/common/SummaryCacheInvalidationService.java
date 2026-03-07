package com.beniamin.finvista.common;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SummaryCacheInvalidationService {
	private final ExpiringMemoryCacheService cacheService;

	public void evictForUser(UUID userId) {
		if (userId == null) {
			return;
		}
		cacheService.evictByPrefix("dashboard:" + userId + ":");
		cacheService.evictByPrefix("report:" + userId + ":");
	}
}
