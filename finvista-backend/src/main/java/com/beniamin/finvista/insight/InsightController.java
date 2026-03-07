package com.beniamin.finvista.insight;

import com.beniamin.finvista.insight.dto.InsightItemResponse;
import com.beniamin.finvista.insight.dto.InsightActionResponse;
import com.beniamin.finvista.insight.dto.CashflowForecastResponse;
import com.beniamin.finvista.insight.dto.InsightAnomalyResponse;
import com.beniamin.finvista.insight.dto.InsightStatusResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/insights")
@RequiredArgsConstructor
public class InsightController {
	private final InsightService insightService;

	@GetMapping
	public ResponseEntity<List<InsightItemResponse>> insights(
		Authentication authentication,
		@RequestParam(required = false) Integer days
	) {
		return ResponseEntity.ok(insightService.generateInsights(authentication, days));
	}

	@GetMapping("/status")
	public ResponseEntity<InsightStatusResponse> status(Authentication authentication) {
		return ResponseEntity.ok(insightService.status(authentication));
	}

	@GetMapping("/actions")
	public ResponseEntity<List<InsightActionResponse>> actions(Authentication authentication) {
		return ResponseEntity.ok(insightService.actions(authentication));
	}

	@GetMapping("/forecast")
	public ResponseEntity<CashflowForecastResponse> forecast(
		Authentication authentication,
		@RequestParam(required = false) Integer days
	) {
		return ResponseEntity.ok(insightService.forecast(authentication, days));
	}

	@GetMapping("/anomalies")
	public ResponseEntity<List<InsightAnomalyResponse>> anomalies(Authentication authentication) {
		return ResponseEntity.ok(insightService.anomalies(authentication));
	}
}
