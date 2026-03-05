package com.beniamin.finvista.report.dto;

import java.math.BigDecimal;

public record ReportCategoryTotal(
	String category,
	BigDecimal amount
) {
}
