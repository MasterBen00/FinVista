package com.beniamin.finvista.ai;

import com.beniamin.finvista.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class GeminiAiClient implements AiProviderClient {
	private final AiProperties aiProperties;

	@Override
	public boolean supports(String provider) {
		return "gemini".equalsIgnoreCase(provider);
	}

	@Override
	public String generate(String prompt) {
		AiProperties.GeminiProperties config = aiProperties.gemini();
		if (config == null || isBlank(config.baseUrl()) || isBlank(config.apiKey()) || isBlank(config.model())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", "AI provider gemini is not configured");
		}

		WebClient client = WebClient.builder()
			.baseUrl(config.baseUrl())
			.defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
			.build();

		JsonNode response = client.post()
			.uri(uriBuilder -> uriBuilder
				.path("/models/" + config.model() + ":generateContent")
				.queryParam("key", config.apiKey())
				.build())
			.bodyValue(java.util.Map.of(
				"contents", List.of(
					java.util.Map.of(
						"parts", List.of(java.util.Map.of("text", prompt))
					)
				),
				"generationConfig", java.util.Map.of(
					"temperature", 0.3
				)
			))
			.retrieve()
			.bodyToMono(JsonNode.class)
			.block(Duration.ofSeconds(Math.max(10, aiProperties.timeoutSeconds())));

		return response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
