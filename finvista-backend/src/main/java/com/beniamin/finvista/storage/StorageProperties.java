package com.beniamin.finvista.storage;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
	String receiptsDir,
	long maxReceiptFileSizeBytes,
	List<String> allowedReceiptContentTypes
) {
}

