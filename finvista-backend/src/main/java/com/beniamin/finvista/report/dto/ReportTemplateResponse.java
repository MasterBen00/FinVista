package com.beniamin.finvista.report.dto;

public record ReportTemplateResponse(
	String key,
	String title,
	String description,
	boolean proOnly
) {
}
