package com.beniamin.finvista.report.dto;

import com.beniamin.finvista.transaction.TransactionType;
import java.math.BigDecimal;

public record ReportTypeTotal(
	TransactionType type,
	BigDecimal amount
) {
}
