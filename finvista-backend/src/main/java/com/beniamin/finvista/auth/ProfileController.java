package com.beniamin.finvista.auth;

import com.beniamin.finvista.auth.dto.UpdateProfileRequest;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
	private final AuthService authService;

	@PutMapping
	public ResponseEntity<UserProfileResponse> updateProfile(
		Authentication authentication,
		@Valid @RequestBody UpdateProfileRequest request
	) {
		return ResponseEntity.ok(authService.updateProfile(authentication, request));
	}
}
