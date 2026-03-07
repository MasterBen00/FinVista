package com.beniamin.finvista.onboarding;

import com.beniamin.finvista.onboarding.dto.CompleteOnboardingRequest;
import com.beniamin.finvista.onboarding.dto.OnboardingCompleteResponse;
import com.beniamin.finvista.onboarding.dto.OnboardingStatusResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/onboarding")
@RequiredArgsConstructor
public class OnboardingController {
	private final OnboardingService onboardingService;

	@GetMapping("/status")
	public ResponseEntity<OnboardingStatusResponse> status(Authentication authentication) {
		return ResponseEntity.ok(onboardingService.status(authentication));
	}

	@PostMapping("/complete")
	public ResponseEntity<OnboardingCompleteResponse> complete(
		Authentication authentication,
		@Valid @RequestBody CompleteOnboardingRequest request
	) {
		return ResponseEntity.ok(onboardingService.complete(authentication, request));
	}

	@PostMapping("/sample-data")
	public ResponseEntity<OnboardingCompleteResponse> sampleData(Authentication authentication) {
		return ResponseEntity.ok(onboardingService.seedSample(authentication));
	}
}
