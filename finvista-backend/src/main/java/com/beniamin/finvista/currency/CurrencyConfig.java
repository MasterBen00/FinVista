package com.beniamin.finvista.currency;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(CurrencyProperties.class)
public class CurrencyConfig {
	@Bean
	WebClient.Builder webClientBuilder() {
		return WebClient.builder();
	}
}
