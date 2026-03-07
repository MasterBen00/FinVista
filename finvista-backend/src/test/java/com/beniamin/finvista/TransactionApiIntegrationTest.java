package com.beniamin.finvista;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpCookie;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
	"app.storage.receipts-dir=build/test-receipts",
	"app.storage.max-receipt-file-size-bytes=5242880",
	"app.storage.allowed-receipt-content-types=image/png,application/octet-stream,application/pdf,image/jpeg,image/webp"
})
class TransactionApiIntegrationTest {
	@LocalServerPort
	private int port;

	@Test
	void createAndListTransactionsWithAuthCookie() {
		WebTestClient client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
		HttpCookie csrfCookie = fetchCsrfCookie(client);

		WebTestClient.ResponseSpec register = client.post()
			.uri("/api/auth/register")
			.cookie(csrfCookie.getName(), csrfCookie.getValue())
			.header("X-XSRF-TOKEN", csrfCookie.getValue())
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
			.cookie(csrfCookie.getName(), csrfCookie.getValue())
			.header("X-XSRF-TOKEN", csrfCookie.getValue())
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

	@Test
	void uploadReceiptWithAuthCookie() {
		WebTestClient client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
		HttpCookie csrfCookie = fetchCsrfCookie(client);

		WebTestClient.ResponseSpec register = client.post()
			.uri("/api/auth/register")
			.cookie(csrfCookie.getName(), csrfCookie.getValue())
			.header("X-XSRF-TOKEN", csrfCookie.getValue())
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""
				{"fullName":"Receipt User","email":"receipt@example.com","password":"Password123!"}
				""")
			.exchange()
			.expectStatus().isOk();
		HttpCookie accessCookie = cookie(register, "finvista_access_token");

		ByteArrayResource fileResource = new ByteArrayResource("receipt-content".getBytes()) {
			@Override
			public String getFilename() {
				return "receipt.png";
			}
		};
		LinkedMultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
		body.add("file", fileResource);

		client.post()
			.uri("/api/transactions/receipts")
			.cookie(accessCookie.getName(), accessCookie.getValue())
			.cookie(csrfCookie.getName(), csrfCookie.getValue())
			.header("X-XSRF-TOKEN", csrfCookie.getValue())
			.contentType(MediaType.MULTIPART_FORM_DATA)
			.bodyValue(body)
			.exchange()
			.expectStatus().isCreated()
			.expectBody()
			.jsonPath("$.url").value(url -> {
				if (url == null || !url.toString().startsWith("/api/transactions/receipts/")) {
					throw new IllegalStateException("Expected receipt URL in upload response");
				}
			});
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
