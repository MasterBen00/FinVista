package com.beniamin.finvista.report;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.audit.AuditLogRepository;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.common.ExpiringMemoryCacheService;
import com.beniamin.finvista.currency.CurrencyConversionService;
import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import com.beniamin.finvista.report.dto.CreateReportScheduleRequest;
import com.beniamin.finvista.report.dto.FreelancerTaxSummaryResponse;
import com.beniamin.finvista.report.dto.ReportCategoryTotal;
import com.beniamin.finvista.report.dto.ReportScheduleResponse;
import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import com.beniamin.finvista.report.dto.ReportTemplateResponse;
import com.beniamin.finvista.report.dto.ReportTypeTotal;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionMapper;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.PlanAccessService;
import com.beniamin.finvista.plan.PlanPolicyService;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.Duration;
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
	private final PlanPolicyService planPolicyService;
	private final ReportScheduleRepository reportScheduleRepository;
	private final AuditLogRepository auditLogRepository;
	private final AuditService auditService;
	private final EmailService emailService;
	private final ExpiringMemoryCacheService cacheService;

	@Transactional(readOnly = true)
	public ReportSummaryResponse summary(
		Authentication authentication,
		LocalDate fromDate,
		LocalDate toDate,
		Integer month,
		Integer year,
		Integer transactionLimit
	) {
		if (fromDate != null || toDate != null) {
			planAccessService.requirePro(authentication, "advanced_reports_custom_range", "Custom range reports");
		}
		int effectiveLimit = clampTransactionLimit(transactionLimit);
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		UUID userId = requirePrincipal(authentication).id();
		String defaultCurrency = loadDefaultCurrency(authentication);
		String cacheKey = "report:%s:%s:%s:%d".formatted(userId, dateRange.fromDate(), dateRange.toDate(), effectiveLimit);
		return cacheService.getOrCompute(
			cacheKey,
			Duration.ofSeconds(60),
			() -> {
				List<TransactionEntry> transactions = loadTransactions(userId, dateRange);
				return toSummary(dateRange, transactions, defaultCurrency, effectiveLimit);
			}
		);
	}

	@Transactional(readOnly = true)
	public List<ReportTemplateResponse> templates(Authentication authentication) {
		AppUser user = loadUser(authentication);
		boolean isPro = effectivePlan(user) == com.beniamin.finvista.user.UserPlan.PRO;
		return List.of(
			new ReportTemplateResponse(
				"monthly_overview",
				"Monthly Overview",
				"Core monthly income, expense and savings snapshot.",
				false
			),
			new ReportTemplateResponse(
				"spending_deep_dive",
				"Spending Deep Dive",
				"Top category splits and risk patterns for optimization.",
				true
			),
			new ReportTemplateResponse(
				"freelancer_tax",
				"Freelancer Tax Summary",
				"Income summary with reserve suggestion for tax planning.",
				true
			)
		).stream()
			.map(item -> item.proOnly() && !isPro
				? new ReportTemplateResponse(item.key(), item.title(), item.description() + " (Pro required)", true)
				: item
			)
			.toList();
	}

	@Transactional(readOnly = true)
	public FreelancerTaxSummaryResponse freelancerSummary(Authentication authentication, Integer year) {
		planAccessService.requirePro(authentication, "advanced_reports_freelancer_summary", "Freelancer summary");
		int effectiveYear = year == null ? LocalDate.now(ZoneOffset.UTC).getYear() : year;
		if (effectiveYear < 1970 || effectiveYear > 2200) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is out of range");
		}
		UUID userId = requirePrincipal(authentication).id();
		String defaultCurrency = loadDefaultCurrency(authentication);
		BigDecimal annualIncome = BigDecimal.ZERO;
		List<FreelancerTaxSummaryResponse.FreelancerMonthItem> monthly = new java.util.ArrayList<>();
		for (int month = 1; month <= 12; month++) {
			YearMonth ym = YearMonth.of(effectiveYear, month);
			List<TransactionEntry> entries = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
				userId,
				ym.atDay(1),
				ym.atEndOfMonth()
			);
			BigDecimal freelance = entries.stream()
				.filter(tx -> tx.getType() == TransactionType.INCOME)
				.filter(tx -> tx.getCategory() != null && tx.getCategory().toLowerCase().contains("freelance"))
				.map(tx -> currencyConversionService.convert(tx.getAmount(), tx.getCurrency(), defaultCurrency, tx.getTransactionDate()))
				.reduce(BigDecimal.ZERO, BigDecimal::add);
			annualIncome = annualIncome.add(freelance);
			monthly.add(new FreelancerTaxSummaryResponse.FreelancerMonthItem(month, freelance.setScale(2, RoundingMode.HALF_UP)));
		}
		BigDecimal estimatedTaxReserve = annualIncome.multiply(BigDecimal.valueOf(0.15)).setScale(2, RoundingMode.HALF_UP);
		BigDecimal avg = annualIncome.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
		return new FreelancerTaxSummaryResponse(
			effectiveYear,
			defaultCurrency,
			annualIncome.setScale(2, RoundingMode.HALF_UP),
			estimatedTaxReserve,
			avg,
			monthly
		);
	}

	@Transactional(readOnly = true)
	public List<ReportScheduleResponse> schedules(Authentication authentication) {
		UUID userId = requirePrincipal(authentication).id();
		return reportScheduleRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::toScheduleResponse).toList();
	}

	@Transactional
	public ReportScheduleResponse createSchedule(Authentication authentication, CreateReportScheduleRequest request) {
		planAccessService.requirePro(authentication, "advanced_reports_scheduled_email", "Scheduled report emails");
		AppUser user = loadUser(authentication);
		var policy = planPolicyService.effectivePolicy(user);
		long activeSchedules = reportScheduleRepository.countByUser_IdAndActiveTrue(user.getId());
		if (activeSchedules >= policy.maxActiveReportSchedules()) {
			throw new ApiException(
				HttpStatus.PAYMENT_REQUIRED,
				"PLAN_LIMIT_REACHED",
				"Active scheduled report limit reached for your current plan."
			);
		}
		validateTemplateAccess(request.templateKey(), user);
		ZoneId zoneId = parseZone(request.timezone());
		ReportSchedule schedule = new ReportSchedule();
		schedule.setUser(user);
		schedule.setTemplateKey(normalizeTemplateKey(request.templateKey()));
		schedule.setFrequency(request.frequency());
		schedule.setTimezone(zoneId.getId());
		schedule.setEmailTo(request.emailTo().trim().toLowerCase());
		schedule.setActive(true);
		schedule.setNextRunAt(nextRunAt(zoneId, request.frequency(), Instant.now()));
		return toScheduleResponse(reportScheduleRepository.save(schedule));
	}

	@Transactional
	public void deleteSchedule(Authentication authentication, UUID id) {
		UUID userId = requirePrincipal(authentication).id();
		ReportSchedule schedule = reportScheduleRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEDULE_NOT_FOUND", "Report schedule not found"));
		reportScheduleRepository.delete(schedule);
	}

	@Transactional
	public ReportScheduleResponse toggleSchedule(Authentication authentication, UUID id, boolean active) {
		UUID userId = requirePrincipal(authentication).id();
		ReportSchedule schedule = reportScheduleRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SCHEDULE_NOT_FOUND", "Report schedule not found"));
		schedule.setActive(active);
		if (active && (schedule.getNextRunAt() == null || schedule.getNextRunAt().isBefore(Instant.now()))) {
			ZoneId zoneId = parseZone(schedule.getTimezone());
			schedule.setNextRunAt(nextRunAt(zoneId, schedule.getFrequency(), Instant.now()));
		}
		return toScheduleResponse(reportScheduleRepository.save(schedule));
	}

	@Transactional
	public int processDueSchedules() {
		Instant now = Instant.now();
		List<ReportSchedule> due = reportScheduleRepository.findByActiveIsTrueAndNextRunAtBefore(now.plusSeconds(1));
		int sent = 0;
		for (ReportSchedule schedule : due) {
			try {
				LocalDate date = LocalDate.now(ZoneOffset.UTC);
				DateRange dateRange = new DateRange(date.withDayOfMonth(1), date.withDayOfMonth(date.lengthOfMonth()));
				UUID userId = schedule.getUser().getId();
				List<TransactionEntry> transactions = transactionRepository
					.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
						userId,
						dateRange.fromDate(),
						dateRange.toDate()
					);
				ReportSummaryResponse summary = toSummary(dateRange, transactions, schedule.getUser().getDefaultCurrency());
				String subject = "FinVista scheduled report - " + schedule.getTemplateKey();
				String body = buildScheduledEmailBody(schedule, summary);
				emailService.send(new EmailSendRequest(
					schedule.getUser().getId(),
					schedule.getEmailTo(),
					subject,
					body,
					null,
					"scheduled_report",
					schedule.getUser().getLanguage()
				));
				ZoneId zoneId = parseZone(schedule.getTimezone());
				schedule.setNextRunAt(nextRunAt(zoneId, schedule.getFrequency(), now));
				reportScheduleRepository.save(schedule);
				sent++;
			} catch (Exception ignored) {
				ZoneId zoneId = parseZone(schedule.getTimezone());
				schedule.setNextRunAt(nextRunAt(zoneId, schedule.getFrequency(), now));
				reportScheduleRepository.save(schedule);
			}
		}
		return sent;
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
		AppUser user = loadUser(authentication);
		enforceMonthlyExportQuota(user);
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		UUID userId = requirePrincipal(authentication).id();
		List<TransactionEntry> transactions = loadTransactions(userId, dateRange);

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
		logExport(user, "REPORT_EXPORT_CSV", dateRange);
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
		AppUser user = loadUser(authentication);
		enforceMonthlyExportQuota(user);
		DateRange dateRange = resolveDateRange(fromDate, toDate, month, year);
		UUID userId = requirePrincipal(authentication).id();
		List<TransactionEntry> transactions = loadTransactions(userId, dateRange);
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
		logExport(user, "REPORT_EXPORT_PDF", dateRange);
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
		return toSummary(dateRange, transactions, defaultCurrency, 200);
	}

	private ReportSummaryResponse toSummary(
		DateRange dateRange,
		List<TransactionEntry> transactions,
		String defaultCurrency,
		int transactionLimit
	) {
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
			transactions.stream().limit(transactionLimit).map(transactionMapper::toResponse).toList()
		);
	}

	private List<TransactionEntry> loadTransactions(UUID userId, DateRange dateRange) {
		return transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
			userId,
			dateRange.fromDate(),
			dateRange.toDate()
		);
	}

	private int clampTransactionLimit(Integer transactionLimit) {
		if (transactionLimit == null) {
			return 100;
		}
		if (transactionLimit < 20) {
			return 20;
		}
		return Math.min(transactionLimit, 300);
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

	private AppUser loadUser(Authentication authentication) {
		UUID userId = requirePrincipal(authentication).id();
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private com.beniamin.finvista.user.UserPlan effectivePlan(AppUser user) {
		return user.getPlan() == null ? com.beniamin.finvista.user.UserPlan.FREE : user.getPlan();
	}

	private void validateTemplateAccess(String templateKey, AppUser user) {
		String key = normalizeTemplateKey(templateKey);
		if ("monthly_overview".equals(key)) {
			return;
		}
		if (effectivePlan(user) != com.beniamin.finvista.user.UserPlan.PRO) {
			throw new ApiException(HttpStatus.FORBIDDEN, "PLAN_UPGRADE_REQUIRED", "This template requires Pro plan");
		}
	}

	private String normalizeTemplateKey(String value) {
		if (value == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "templateKey is required");
		}
		String key = value.trim().toLowerCase();
		if (!List.of("monthly_overview", "spending_deep_dive", "freelancer_tax").contains(key)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Unsupported templateKey");
		}
		return key;
	}

	private ZoneId parseZone(String timezone) {
		try {
			return ZoneId.of(timezone);
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid timezone");
		}
	}

	private Instant nextRunAt(ZoneId zoneId, ReportScheduleFrequency frequency, Instant from) {
		ZonedDateTime now = ZonedDateTime.ofInstant(from, zoneId);
		return switch (frequency) {
			case DAILY -> now.plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0).toInstant();
			case WEEKLY -> now.plusWeeks(1).withHour(8).withMinute(0).withSecond(0).withNano(0).toInstant();
			case MONTHLY -> now.plusMonths(1).withDayOfMonth(1).withHour(8).withMinute(0).withSecond(0).withNano(0).toInstant();
		};
	}

	private ReportScheduleResponse toScheduleResponse(ReportSchedule item) {
		return new ReportScheduleResponse(
			item.getId(),
			item.getTemplateKey(),
			item.getFrequency(),
			item.getTimezone(),
			item.getEmailTo(),
			item.isActive(),
			item.getNextRunAt(),
			item.getCreatedAt()
		);
	}

	private String buildScheduledEmailBody(ReportSchedule schedule, ReportSummaryResponse summary) {
		return """
			Hello,

			Your scheduled FinVista report (%s) is ready.

			Period: %s to %s
			Currency: %s
			Income: %s
			Expense: %s
			Net: %s
			Savings rate: %s%%

			Top categories:
			%s

			Regards,
			FinVista
			""".formatted(
			schedule.getTemplateKey(),
			summary.fromDate(),
			summary.toDate(),
			summary.summaryCurrency(),
			summary.totalIncome().setScale(2, RoundingMode.HALF_UP),
			summary.totalExpense().setScale(2, RoundingMode.HALF_UP),
			summary.netAmount().setScale(2, RoundingMode.HALF_UP),
			summary.savingsRate().setScale(2, RoundingMode.HALF_UP),
			summary.totalsByCategory().stream()
				.limit(5)
				.map(item -> "- " + item.category() + ": " + item.amount().setScale(2, RoundingMode.HALF_UP))
				.reduce("", (a, b) -> a + b + "\n")
		);
	}

	private void enforceMonthlyExportQuota(AppUser user) {
		var policy = planPolicyService.effectivePolicy(user);
		int monthlyLimit = policy.monthlyReportExports();
		if (monthlyLimit <= 0) {
			return;
		}
		LocalDate now = LocalDate.now(ZoneOffset.UTC);
		Instant fromAt = now.withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
		Instant toAt = now.plusMonths(1).withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
		long used = auditLogRepository.countByActorUserIdAndActionInAndCreatedAtBetween(
			user.getId(),
			List.of("REPORT_EXPORT_CSV", "REPORT_EXPORT_PDF"),
			fromAt,
			toAt
		);
		if (used >= monthlyLimit) {
			throw new ApiException(
				HttpStatus.TOO_MANY_REQUESTS,
				"REPORT_EXPORT_LIMIT_REACHED",
				"Monthly report export limit reached for your current plan."
			);
		}
	}

	private void logExport(AppUser user, String action, DateRange range) {
		auditService.log(
			user.getId(),
			user.getEmail(),
			action,
			"REPORT",
			null,
			AuditStatus.SUCCESS,
			"Report exported",
			Map.of("fromDate", range.fromDate().toString(), "toDate", range.toDate().toString())
		);
	}

	private record DateRange(LocalDate fromDate, LocalDate toDate) {
	}
}
