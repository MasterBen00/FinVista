package com.beniamin.finvista.report;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.report.dto.ReportCategoryTotal;
import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import com.beniamin.finvista.report.dto.ReportTypeTotal;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionMapper;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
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

	@Transactional(readOnly = true)
	public ReportSummaryResponse summary(
		Authentication authentication,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		List<TransactionEntry> transactions = loadTransactions(authentication, dateRange);
		return toSummary(dateRange, transactions);
	}

	@Transactional(readOnly = true)
	public byte[] exportCsv(
		Authentication authentication,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year
	) {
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
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		List<TransactionEntry> transactions = loadTransactions(authentication, dateRange);
		ReportSummaryResponse summary = toSummary(dateRange, transactions);

		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try {
			PdfWriter writer = new PdfWriter(output);
			PdfDocument pdf = new PdfDocument(writer);
			Document document = new Document(pdf);
			document.add(new Paragraph("FinVista Report").setFontSize(18));
			document.add(new Paragraph("Period: " + dateRange.fromDate() + " to " + dateRange.toDate()));
			document.add(new Paragraph(" "));
			document.add(new Paragraph("Income: " + summary.totalIncome()));
			document.add(new Paragraph("Expense: " + summary.totalExpense()));
			document.add(new Paragraph("Net: " + summary.netAmount()));
			document.add(new Paragraph("Savings Rate: " + summary.savingsRate() + "%"));
			document.add(new Paragraph("Transactions: " + summary.transactionCount()));
			document.add(new Paragraph(" "));

			Table table = new Table(new float[]{2, 2, 3, 2, 2});
			table.addHeaderCell(new Cell().add(new Paragraph("Date")));
			table.addHeaderCell(new Cell().add(new Paragraph("Type")));
			table.addHeaderCell(new Cell().add(new Paragraph("Category")));
			table.addHeaderCell(new Cell().add(new Paragraph("Amount")));
			table.addHeaderCell(new Cell().add(new Paragraph("Currency")));
			for (TransactionEntry tx : transactions) {
				table.addCell(tx.getTransactionDate().toString());
				table.addCell(tx.getType().name());
				table.addCell(valueOrEmpty(tx.getCategory()));
				table.addCell(tx.getAmount().toString());
				table.addCell(valueOrEmpty(tx.getCurrency()));
			}
			document.add(table);
			document.close();
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF_EXPORT_FAILED", "Failed to generate PDF report");
		}
		return output.toByteArray();
	}

	private ReportSummaryResponse toSummary(DateRange dateRange, List<TransactionEntry> transactions) {
		BigDecimal income = BigDecimal.ZERO;
		BigDecimal expense = BigDecimal.ZERO;
		Map<TransactionType, BigDecimal> byType = new LinkedHashMap<>();
		Map<String, BigDecimal> byCategory = new LinkedHashMap<>();

		for (TransactionEntry tx : transactions) {
			byType.put(tx.getType(), byType.getOrDefault(tx.getType(), BigDecimal.ZERO).add(tx.getAmount()));
			byCategory.put(tx.getCategory(), byCategory.getOrDefault(tx.getCategory(), BigDecimal.ZERO).add(tx.getAmount()));
			if (tx.getType() == TransactionType.INCOME) {
				income = income.add(tx.getAmount());
			}
			if (tx.getType() == TransactionType.EXPENSE) {
				expense = expense.add(tx.getAmount());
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

	private record DateRange(LocalDate fromDate, LocalDate toDate) {
	}
}
