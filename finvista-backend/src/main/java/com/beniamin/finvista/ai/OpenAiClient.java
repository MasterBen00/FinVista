package com.beniamin.finvista.ai;

import com.beniamin.finvista.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class OpenAiClient implements AiProviderClient {
	private final AiProperties aiProperties;

	@Override
	public boolean supports(String provider) {
		return "openai".equalsIgnoreCase(provider);
	}

	@Override
	public String generate(String prompt) {
		AiProperties.ProviderProperties config = aiProperties.openai();
		validate(config.baseUrl(), config.apiKey(), config.model(), "openai");
		WebClient client = WebClient.builder()
			.baseUrl(config.baseUrl())
			.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + config.apiKey())
			.defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
			.build();

		JsonNode response = client.post()
			.uri("/chat/completions")
			.bodyValue(java.util.Map.of(
				"model", config.model(),
				"temperature", 0.3,
				"messages", List.of(
					java.util.Map.of("role", "system", "content", "You are a strict JSON assistant."),
					java.util.Map.of("role", "user", "content", prompt)
				)
			))
			.retrieve()
			.bodyToMono(JsonNode.class)
			.block(Duration.ofSeconds(Math.max(10, aiProperties.timeoutSeconds())));

		return response.path("choices").path(0).path("message").path("content").asText("");
	}

	private void validate(String baseUrl, String apiKey, String model, String provider) {
		if (baseUrl == null || baseUrl.isBlank() || apiKey == null || apiKey.isBlank() || model == null || model.isBlank()) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", "AI provider " + provider + " is not configured");
		}
	}
}
