package com.beniamin.finvista.budget;

import java.math.BigDecimal;

public interface BudgetRecommendationRow {
	String getCategory();
	BigDecimal getSuggestedAmount();
	String getCurrency();
}
