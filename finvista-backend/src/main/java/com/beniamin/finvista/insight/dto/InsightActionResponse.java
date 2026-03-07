package com.beniamin.finvista.insight.dto;

public record InsightActionResponse(
	String title,
	String textEn,
	String textBn,
	String priority,
	String route
) {
}
