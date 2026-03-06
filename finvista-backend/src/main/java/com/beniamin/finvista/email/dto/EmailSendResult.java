package com.beniamin.finvista.email.dto;

public record EmailSendResult(
	String provider,
	String providerMessageId
) {
}
