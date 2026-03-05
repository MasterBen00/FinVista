package com.beniamin.finvista;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpCookie;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TransactionApiIntegrationTest {
	@LocalServerPort
	private int port;

	@Test
	void createAndListTransactionsWithAuthCookie() {
		WebTestClient client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();

		WebTestClient.ResponseSpec register = client.post()
			.uri("/api/auth/register")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{"fullName":"Tx User","email":"tx@example.com","password":"Password123!"}
				""")
			.exchange()
			.expectStatus().isOk();

		HttpCookie accessCookie = cookie(register, "finvista_access_token");

		client.post()
			.uri("/api/transactions")
			.cookie(accessCookie.getName(), accessCookie.getValue())
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{
				  "type":"EXPENSE",
				  "amount":450.50,
				  "currency":"BDT",
				  "category":"Food",
				  "description":"Lunch",
				  "notes":"Campus cafeteria",
				  "transactionDate":"2026-03-06"
				}
				""")
			.exchange()
			.expectStatus().isCreated()
			.expectBody()
			.jsonPath("$.category").isEqualTo("Food");

		client.get()
			.uri("/api/transactions?page=0&size=15")
			.cookie(accessCookie.getName(), accessCookie.getValue())
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.totalElements").isEqualTo(1)
			.jsonPath("$.items[0].description").isEqualTo("Lunch");
	}

	private HttpCookie cookie(WebTestClient.ResponseSpec responseSpec, String cookieName) {
		HttpCookie cookie = responseSpec.returnResult(String.class).getResponseCookies().getFirst(cookieName);
		if (cookie == null || cookie.getValue() == null || cookie.getValue().isBlank()) {
			throw new IllegalStateException("Cookie not found or blank: " + cookieName);
		}
		return cookie;
	}
}
