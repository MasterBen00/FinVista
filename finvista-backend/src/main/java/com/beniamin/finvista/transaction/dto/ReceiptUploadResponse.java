package com.beniamin.finvista.transaction.dto;

public record ReceiptUploadResponse(
	String fileName,
	String url,
	String contentType,
	long size
) {
}

