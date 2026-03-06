package com.beniamin.finvista;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpCookie;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiFlowIntegrationTest {
	@LocalServerPort
	private int port;

	@Test
	void registerCreateTransactionAndReadDashboardAndReports() {
		WebTestClient client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
		HttpCookie csrfCookie = fetchCsrfCookie(client);

		WebTestClient.ResponseSpec register = client.post()
			.uri("/api/auth/register")
			.cookie(csrfCookie.getName(), csrfCookie.getValue())
			.header("X-XSRF-TOKEN", csrfCookie.getValue())
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{"fullName":"Flow User","email":"flow@example.com","password":"Password123!"}
				""")
			.exchange()
			.expectStatus().isOk();

		HttpCookie accessCookie = cookie(register, "finvista_access_token");

		client.post()
			.uri("/api/transactions")
			.cookie(accessCookie.getName(), accessCookie.getValue())
			.cookie(csrfCookie.getName(), csrfCookie.getValue())
			.header("X-XSRF-TOKEN", csrfCookie.getValue())
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{
				  "type":"INCOME",
				  "amount":15000,
				  "currency":"BDT",
				  "category":"Freelance",
				  "description":"Project payout",
				  "notes":"",
				  "transactionDate":"2026-03-06"
				}
				""")
			.exchange()
			.expectStatus().isCreated();

		client.get()
			.uri("/api/dashboard/summary")
			.cookie(accessCookie.getName(), accessCookie.getValue())
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.recentTransactions[0].category").isEqualTo("Freelance");

		client.get()
			.uri("/api/reports/summary?month=3&year=2026")
			.cookie(accessCookie.getName(), accessCookie.getValue())
			.exchange()
			.expectStatus().isOk()
			.expectBody()
			.jsonPath("$.transactionCount").isEqualTo(1)
			.jsonPath("$.totalIncome").isEqualTo(15000);
	}

	private HttpCookie cookie(WebTestClient.ResponseSpec responseSpec, String cookieName) {
		HttpCookie cookie = responseSpec.returnResult(String.class).getResponseCookies().getFirst(cookieName);
		if (cookie == null || cookie.getValue() == null || cookie.getValue().isBlank()) {
			throw new IllegalStateException("Cookie not found or blank: " + cookieName);
		}
		return cookie;
	}

	private HttpCookie fetchCsrfCookie(WebTestClient client) {
		WebTestClient.ResponseSpec csrf = client.get()
			.uri("/api/auth/csrf")
			.exchange()
			.expectStatus().isOk();
		return cookie(csrf, "XSRF-TOKEN");
	}
}
