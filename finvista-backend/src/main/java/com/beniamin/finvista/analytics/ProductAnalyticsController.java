package com.beniamin.finvista.analytics;

import com.beniamin.finvista.analytics.dto.ProductAnalyticsEventRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/analytics")
@RequiredArgsConstructor
public class ProductAnalyticsController {
	private final ProductAnalyticsService productAnalyticsService;

	@PostMapping("/events")
	public ResponseEntity<Void> track(
		Authentication authentication,
		@Valid @RequestBody ProductAnalyticsEventRequest request
	) {
		productAnalyticsService.track(authentication, request);
		return ResponseEntity.accepted().build();
	}
}
