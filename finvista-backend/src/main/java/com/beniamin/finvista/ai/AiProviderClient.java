package com.beniamin.finvista.ai;

public interface AiProviderClient {
	boolean supports(String provider);

	String generate(String prompt);
}
