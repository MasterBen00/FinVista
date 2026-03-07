package com.beniamin.finvista.engagement;

import com.beniamin.finvista.engagement.dto.BangladeshNudgeResponse;
import com.beniamin.finvista.engagement.dto.EngagementPreferenceRequest;
import com.beniamin.finvista.engagement.dto.EngagementPreferenceResponse;
import com.beniamin.finvista.engagement.dto.HabitStatusResponse;
import com.beniamin.finvista.engagement.dto.RetentionStatusResponse;
import com.beniamin.finvista.engagement.dto.TrustSignalsResponse;
import com.beniamin.finvista.engagement.dto.WeeklySummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/engagement")
@RequiredArgsConstructor
public class EngagementController {
	private final EngagementService engagementService;

	@GetMapping("/weekly-summary")
	public ResponseEntity<WeeklySummaryResponse> weeklySummary(
		Authentication authentication,
		@RequestParam(required = false) Integer days
	) {
		return ResponseEntity.ok(engagementService.weeklySummary(authentication, days));
	}

	@GetMapping("/habit-status")
	public ResponseEntity<HabitStatusResponse> habitStatus(Authentication authentication) {
		return ResponseEntity.ok(engagementService.habitStatus(authentication));
	}

	@GetMapping("/retention-status")
	public ResponseEntity<RetentionStatusResponse> retentionStatus(Authentication authentication) {
		return ResponseEntity.ok(engagementService.retentionStatus(authentication));
	}

	@GetMapping("/trust-signals")
	public ResponseEntity<TrustSignalsResponse> trustSignals(Authentication authentication) {
		return ResponseEntity.ok(engagementService.trustSignals(authentication));
	}

	@GetMapping("/bangladesh-nudge")
	public ResponseEntity<BangladeshNudgeResponse> bangladeshNudge(Authentication authentication) {
		return ResponseEntity.ok(engagementService.bangladeshNudge(authentication));
	}

	@GetMapping("/preferences")
	public ResponseEntity<EngagementPreferenceResponse> preferences(Authentication authentication) {
		return ResponseEntity.ok(engagementService.preferences(authentication));
	}

	@PutMapping("/preferences")
	public ResponseEntity<EngagementPreferenceResponse> updatePreferences(
		Authentication authentication,
		@Valid @RequestBody EngagementPreferenceRequest request
	) {
		return ResponseEntity.ok(engagementService.updatePreferences(authentication, request));
	}
}
