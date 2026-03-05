package com.beniamin.finvista.dashboard.dto;

import java.math.BigDecimal;

public record CategoryBreakdownItem(
	String category,
	BigDecimal amount
) {
}
