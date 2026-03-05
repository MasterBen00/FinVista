package com.beniamin.finvista.ai;

import com.beniamin.finvista.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class OllamaAiClient implements AiProviderClient {
	private final AiProperties aiProperties;

	@Override
	public boolean supports(String provider) {
		return "ollama".equalsIgnoreCase(provider);
	}

	@Override
	public String generate(String prompt) {
		AiProperties.ProviderProperties config = aiProperties.ollama();
		if (config == null || isBlank(config.baseUrl()) || isBlank(config.model())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", "AI provider ollama is not configured");
		}
		WebClient client = WebClient.builder()
			.baseUrl(config.baseUrl())
			.defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
			.build();

		JsonNode response = client.post()
			.uri("/api/generate")
			.bodyValue(java.util.Map.of(
				"model", config.model(),
				"prompt", prompt,
				"stream", false
			))
			.retrieve()
			.bodyToMono(JsonNode.class)
			.block(Duration.ofSeconds(Math.max(10, aiProperties.timeoutSeconds())));

		return response.path("response").asText("");
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
