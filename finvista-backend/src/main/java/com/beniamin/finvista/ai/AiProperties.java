package com.beniamin.finvista.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(
	String provider,
	String failoverOrder,
	int timeoutSeconds,
	GuardrailProperties guardrail,
	ProviderProperties groq,
	ProviderProperties openai,
	ProviderProperties ollama,
	GeminiProperties gemini
) {
	public record GuardrailProperties(
		int cooldownSeconds,
		int maxRequestsPerWindow,
		int windowSeconds,
		int dailyLimit,
		PlanGuardrailProperties free,
		PlanGuardrailProperties pro
	) {
	}

	public record PlanGuardrailProperties(
		int cooldownSeconds,
		int maxRequestsPerWindow,
		int windowSeconds,
		int dailyLimit
	) {
	}

	public record ProviderProperties(
		String baseUrl,
		String apiKey,
		String model
	) {
	}

	public record GeminiProperties(
		String baseUrl,
		String apiKey,
		String model
	) {
	}
}
