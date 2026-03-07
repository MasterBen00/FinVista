package com.beniamin.finvista.report.dto;

import java.math.BigDecimal;
import java.util.List;

public record FreelancerTaxSummaryResponse(
	int year,
	String summaryCurrency,
	BigDecimal freelanceIncome,
	BigDecimal estimatedTaxReserve,
	BigDecimal avgMonthlyFreelanceIncome,
	List<FreelancerMonthItem> monthly
) {
	public record FreelancerMonthItem(
		int month,
		BigDecimal income
	) {
	}
}
