package com.beniamin.finvista;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthRefreshRotationIntegrationTest {
	@LocalServerPort
	private int port;

	@Test
	void refreshTokenIsRotatedAndOldTokenIsRejected() {
		WebTestClient client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();

		WebTestClient.ResponseSpec register = client.post()
			.uri("/api/auth/register")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{"fullName":"Test User","email":"rotation@example.com","password":"Password123!"}
				""")
			.exchange()
			.expectStatus().isOk();

		String refreshToken = cookieValue(register, "finvista_refresh_token");

		client.post()
			.uri("/api/auth/refresh")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{"refreshToken":"%s"}
				""".formatted(refreshToken))
			.exchange()
			.expectStatus().isOk();

		client.post()
			.uri("/api/auth/refresh")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{"refreshToken":"%s"}
				""".formatted(refreshToken))
			.exchange()
			.expectStatus().isUnauthorized()
			.expectBody()
			.jsonPath("$.code").isEqualTo("INVALID_TOKEN");
	}

	private String cookieValue(WebTestClient.ResponseSpec responseSpec, String cookieName) {
		String value = responseSpec.returnResult(String.class).getResponseCookies().getFirst(cookieName).getValue();
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("Cookie not found or blank: " + cookieName);
		}
		return value;
	}
}
