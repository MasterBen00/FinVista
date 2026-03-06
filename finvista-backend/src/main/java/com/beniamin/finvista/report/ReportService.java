package com.beniamin.finvista.report;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.currency.CurrencyConversionService;
import com.beniamin.finvista.report.dto.ReportCategoryTotal;
import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import com.beniamin.finvista.report.dto.ReportTypeTotal;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionMapper;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.PlanAccessService;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {
	private final TransactionRepository transactionRepository;
	private final TransactionMapper transactionMapper;
	private final AppUserRepository appUserRepository;
	private final CurrencyConversionService currencyConversionService;
	private final PlanAccessService planAccessService;

	@Transactional(readOnly = true)
	public ReportSummaryResponse summary(
		Authentication authentication,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
		if (fromDate != null || toDate != null) {
			planAccessService.requirePro(authentication, "advanced_reports_custom_range", "Custom range reports");
		}
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		List<TransactionEntry> transactions = loadTransactions(authentication, dateRange);
		String defaultCurrency = loadDefaultCurrency(authentication);
		return toSummary(dateRange, transactions, defaultCurrency);
	}

	@Transactional(readOnly = true)
	public ReportSummaryResponse summaryForUsers(
		Authentication authentication,
		List<UUID> userIds,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		List<TransactionEntry> transactions = transactionRepository
			.findByUser_IdInAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(userIds, dateRange.fromDate(), dateRange.toDate());
		String defaultCurrency = loadDefaultCurrency(authentication);
		return toSummary(dateRange, transactions, defaultCurrency);
	}

	@Transactional(readOnly = true)
	public byte[] exportCsv(
		Authentication authentication,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
		planAccessService.requirePro(authentication, "advanced_reports_export_csv", "CSV export");
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		List<TransactionEntry> transactions = loadTransactions(authentication, dateRange);

		StringBuilder csv = new StringBuilder();
		csv.append("date,type,category,amount,currency,description,notes\n");
		for (TransactionEntry tx : transactions) {
			csv.append(tx.getTransactionDate()).append(',');
			csv.append(tx.getType()).append(',');
			csv.append(escapeCsv(tx.getCategory())).append(',');
			csv.append(tx.getAmount()).append(',');
			csv.append(tx.getCurrency()).append(',');
			csv.append(escapeCsv(tx.getDescription())).append(',');
			csv.append(escapeCsv(tx.getNotes())).append('\n');
		}
		return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
	}

	@Transactional(readOnly = true)
	public byte[] exportPdf(
		Authentication authentication,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
		planAccessService.requirePro(authentication, "advanced_reports_export_pdf", "PDF export");
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		List<TransactionEntry> transactions = loadTransactions(authentication, dateRange);
		String defaultCurrency = loadDefaultCurrency(authentication);
		ReportSummaryResponse summary = toSummary(dateRange, transactions, defaultCurrency);

		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try {
			PdfWriter writer = new PdfWriter(output);
			PdfDocument pdf = new PdfDocument(writer);
			Document document = new Document(pdf);
			document.add(
				new Paragraph("FinVista Financial Report")
					.setFontSize(20)
					.setFontColor(ColorConstants.BLUE)
			);
			document.add(
				new Paragraph("Period: " + dateRange.fromDate() + " to " + dateRange.toDate() + "  |  Currency: " + defaultCurrency)
					.setFontSize(11)
					.setFontColor(ColorConstants.DARK_GRAY)
			);
			document.add(new Paragraph(" "));

			Table metrics = new Table(new float[]{1, 1, 1, 1, 1}).useAllAvailableWidth();
			metrics.addCell(metricCell("Income", summary.totalIncome().setScale(2, RoundingMode.HALF_UP).toPlainString()));
			metrics.addCell(metricCell("Expense", summary.totalExpense().setScale(2, RoundingMode.HALF_UP).toPlainString()));
			metrics.addCell(metricCell("Net", summary.netAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()));
			metrics.addCell(metricCell("Savings %", summary.savingsRate().setScale(2, RoundingMode.HALF_UP) + "%"));
			metrics.addCell(metricCell("Transactions", String.valueOf(summary.transactionCount())));
			document.add(metrics);
			document.add(new Paragraph(" "));

			document.add(new Paragraph("Top Categories").setFontSize(14).setFontColor(ColorConstants.DARK_GRAY));
			Table categories = new Table(new float[]{4, 2}).useAllAvailableWidth();
			categories.addHeaderCell(headerCell("Category"));
			categories.addHeaderCell(headerCell("Amount (" + defaultCurrency + ")"));
			for (ReportCategoryTotal category : summary.totalsByCategory().stream().limit(8).toList()) {
				categories.addCell(bodyCell(category.category()));
				categories.addCell(bodyCell(category.amount().setScale(2, RoundingMode.HALF_UP).toPlainString()).setTextAlignment(TextAlignment.RIGHT));
			}
			document.add(categories);
			document.add(new Paragraph(" "));

			document.add(new Paragraph("Transactions").setFontSize(14).setFontColor(ColorConstants.DARK_GRAY));
			Table table = new Table(new float[]{1.7f, 1.4f, 2.2f, 1.7f, 1.2f, 2.8f}).useAllAvailableWidth();
			table.addHeaderCell(headerCell("Date"));
			table.addHeaderCell(headerCell("Type"));
			table.addHeaderCell(headerCell("Category"));
			table.addHeaderCell(headerCell("Amount"));
			table.addHeaderCell(headerCell("Curr."));
			table.addHeaderCell(headerCell("Description"));
			for (TransactionEntry tx : transactions) {
				table.addCell(bodyCell(tx.getTransactionDate().toString()));
				table.addCell(bodyCell(tx.getType().name()));
				table.addCell(bodyCell(valueOrEmpty(tx.getCategory())));
				table.addCell(bodyCell(tx.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()).setTextAlignment(TextAlignment.RIGHT));
				table.addCell(bodyCell(valueOrEmpty(tx.getCurrency())));
				table.addCell(bodyCell(trimForPdf(valueOrEmpty(tx.getDescription()), 40)));
			}
			document.add(table);
			document.close();
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF_EXPORT_FAILED", "Failed to generate PDF report");
		}
		return output.toByteArray();
	}

	private Cell metricCell(String label, String value) {
		Paragraph text = new Paragraph(label + "\n" + value)
			.setFontSize(10)
			.setTextAlignment(TextAlignment.CENTER);
		return new Cell()
			.add(text)
			.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 1))
			.setPadding(8);
	}

	private Cell headerCell(String value) {
		return new Cell()
			.add(new Paragraph(value).setFontColor(ColorConstants.WHITE).setFontSize(9))
			.setBackgroundColor(ColorConstants.BLUE)
			.setPadding(6)
			.setBorder(new SolidBorder(ColorConstants.WHITE, 0.5f));
	}

	private Cell bodyCell(String value) {
		return new Cell()
			.add(new Paragraph(value).setFontSize(9))
			.setPadding(5)
			.setBorder(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.5f));
	}

	private String trimForPdf(String value, int maxLen) {
		if (value == null || value.length() <= maxLen) {
			return valueOrEmpty(value);
		}
		return value.substring(0, maxLen - 3) + "...";
	}

	private ReportSummaryResponse toSummary(DateRange dateRange, List<TransactionEntry> transactions, String defaultCurrency) {
		BigDecimal income = BigDecimal.ZERO;
		BigDecimal expense = BigDecimal.ZERO;
		Map<TransactionType, BigDecimal> byType = new LinkedHashMap<>();
		Map<String, BigDecimal> byCategory = new LinkedHashMap<>();

		for (TransactionEntry tx : transactions) {
			BigDecimal converted = currencyConversionService.convert(tx.getAmount(), tx.getCurrency(), defaultCurrency, tx.getTransactionDate());
			byType.put(tx.getType(), byType.getOrDefault(tx.getType(), BigDecimal.ZERO).add(converted));
			byCategory.put(tx.getCategory(), byCategory.getOrDefault(tx.getCategory(), BigDecimal.ZERO).add(converted));
			if (tx.getType() == TransactionType.INCOME) {
				income = income.add(converted);
			}
			if (tx.getType() == TransactionType.EXPENSE) {
				expense = expense.add(converted);
			}
		}

		BigDecimal netAmount = income.subtract(expense);
		BigDecimal savingsRate = income.signum() <= 0
			? BigDecimal.ZERO
			: netAmount.multiply(BigDecimal.valueOf(100)).divide(income, 2, RoundingMode.HALF_UP);

		List<ReportTypeTotal> totalsByType = byType.entrySet().stream()
			.sorted(Map.Entry.comparingByKey())
			.map(entry -> new ReportTypeTotal(entry.getKey(), entry.getValue()))
			.toList();

		List<ReportCategoryTotal> totalsByCategory = byCategory.entrySet().stream()
			.sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder()))
			.map(entry -> new ReportCategoryTotal(entry.getKey(), entry.getValue()))
			.toList();

		return new ReportSummaryResponse(
			dateRange.fromDate(),
			dateRange.toDate(),
			defaultCurrency,
			income,
			expense,
			netAmount,
			savingsRate,
			transactions.size(),
			totalsByType,
			totalsByCategory,
			transactions.stream().map(transactionMapper::toResponse).toList()
		);
	}

	private List<TransactionEntry> loadTransactions(Authentication authentication, DateRange dateRange) {
		UUID userId = requirePrincipal(authentication).id();
		return transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
			userId,
			dateRange.fromDate(),
			dateRange.toDate()
		);
	}

	private DateRange resolveDateRange(LocalDate fromDate, LocalDate toDate, Integer month, Integer year) {
		if (month != null && (month < 1 || month > 12)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Month must be between 1 and 12");
		}
		if (year != null && (year < 1970 || year > 2200)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is out of range");
		}
		if (month != null && year == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is required when month is provided");
		}

		if (month != null && year != null) {
			YearMonth ym = YearMonth.of(year, month);
			return new DateRange(ym.atDay(1), ym.atEndOfMonth());
		}

		LocalDate effectiveFrom = fromDate;
		LocalDate effectiveTo = toDate;
		if (effectiveFrom == null && effectiveTo == null) {
			LocalDate now = LocalDate.now(ZoneOffset.UTC);
			effectiveFrom = now.withDayOfMonth(1);
			effectiveTo = now.withDayOfMonth(now.lengthOfMonth());
		}
		if (effectiveFrom == null || effectiveTo == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Both fromDate and toDate are required for custom range");
		}
		if (effectiveFrom.isAfter(effectiveTo)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "fromDate must be before or equal to toDate");
		}
		return new DateRange(effectiveFrom, effectiveTo);
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}

	private String escapeCsv(String value) {
		String safe = valueOrEmpty(value).replace("\"", "\"\"");
		return "\"" + safe + "\"";
	}

	private String valueOrEmpty(String value) {
		return value == null ? "" : value;
	}

	private String loadDefaultCurrency(Authentication authentication) {
		UUID userId = requirePrincipal(authentication).id();
		AppUser user = appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		return user.getDefaultCurrency();
	}

	private record DateRange(LocalDate fromDate, LocalDate toDate) {
	}
}
