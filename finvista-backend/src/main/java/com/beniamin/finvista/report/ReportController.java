package com.beniamin.finvista.report;

import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import com.beniamin.finvista.report.dto.ReportTemplateResponse;
import com.beniamin.finvista.report.dto.FreelancerTaxSummaryResponse;
import com.beniamin.finvista.report.dto.CreateReportScheduleRequest;
import com.beniamin.finvista.report.dto.ReportScheduleResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
	private final ReportService reportService;

	@GetMapping("/summary")
	public ResponseEntity<ReportSummaryResponse> summary(
		Authentication authentication,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year,
		@RequestParam(required = false) Integer transactionLimit
	) {
		return ResponseEntity.ok(reportService.summary(authentication, fromDate, toDate, month, year, transactionLimit));
	}

	@GetMapping(value = "/export/csv", produces = "text/csv")
	public ResponseEntity<byte[]> exportCsv(
		Authentication authentication,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		byte[] content = reportService.exportCsv(authentication, fromDate, toDate, month, year);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType("text/csv"));
		headers.setContentDisposition(ContentDisposition.attachment().filename("finvista-report.csv").build());
		return ResponseEntity.ok().headers(headers).body(content);
	}

	@GetMapping(value = "/export/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> exportPdf(
		Authentication authentication,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
		@RequestParam(required = false) Integer month,
		@RequestParam(required = false) Integer year
	) {
		byte[] content = reportService.exportPdf(authentication, fromDate, toDate, month, year);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_PDF);
		headers.setContentDisposition(ContentDisposition.attachment().filename("finvista-report.pdf").build());
		return ResponseEntity.ok().headers(headers).body(content);
	}

	@GetMapping("/templates")
	public ResponseEntity<List<ReportTemplateResponse>> templates(Authentication authentication) {
		return ResponseEntity.ok(reportService.templates(authentication));
	}

	@GetMapping("/freelancer/summary")
	public ResponseEntity<FreelancerTaxSummaryResponse> freelancerSummary(
		Authentication authentication,
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(reportService.freelancerSummary(authentication, year));
	}

	@GetMapping("/schedules")
	public ResponseEntity<List<ReportScheduleResponse>> schedules(Authentication authentication) {
		return ResponseEntity.ok(reportService.schedules(authentication));
	}

	@PostMapping("/schedules")
	public ResponseEntity<ReportScheduleResponse> createSchedule(
		Authentication authentication,
		@Valid @RequestBody CreateReportScheduleRequest request
	) {
		return ResponseEntity.ok(reportService.createSchedule(authentication, request));
	}

	@DeleteMapping("/schedules/{id}")
	public ResponseEntity<Void> deleteSchedule(Authentication authentication, @PathVariable UUID id) {
		reportService.deleteSchedule(authentication, id);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/schedules/{id}/active")
	public ResponseEntity<ReportScheduleResponse> toggleSchedule(
		Authentication authentication,
		@PathVariable UUID id,
		@RequestParam boolean active
	) {
		return ResponseEntity.ok(reportService.toggleSchedule(authentication, id, active));
	}
}
