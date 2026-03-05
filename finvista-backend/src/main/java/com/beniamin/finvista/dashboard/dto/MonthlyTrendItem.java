package com.beniamin.finvista.dashboard.dto;

import java.math.BigDecimal;

public record MonthlyTrendItem(
	String label,
	BigDecimal income,
	BigDecimal expense
) {
}
