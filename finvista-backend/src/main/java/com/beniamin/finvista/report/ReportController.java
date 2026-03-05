package com.beniamin.finvista.report;

import com.beniamin.finvista.report.dto.ReportSummaryResponse;
import java.time.LocalDate;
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
		@RequestParam(required = false) Integer year
	) {
		return ResponseEntity.ok(reportService.summary(authentication, fromDate, toDate, month, year));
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
}
