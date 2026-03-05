package com.beniamin.finvista.dashboard;

import java.math.BigDecimal;

public interface MonthlyTrendRow {
	Integer getYear();
	Integer getMonth();
	BigDecimal getIncome();
	BigDecimal getExpense();
}
