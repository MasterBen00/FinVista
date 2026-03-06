package com.beniamin.finvista.importer;

import com.beniamin.finvista.importer.dto.CsvImportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
public class CsvImportController {
	private final CsvImportService csvImportService;

	@PostMapping("/csv")
	public ResponseEntity<CsvImportResponse> importCsv(
		Authentication authentication,
		@RequestParam(defaultValue = "GENERIC") CsvImportType type,
		@RequestParam("file") MultipartFile file
	) {
		return ResponseEntity.ok(csvImportService.importCsv(authentication, type, file));
	}

	@GetMapping("/templates/csv")
	public ResponseEntity<byte[]> template(@RequestParam(defaultValue = "GENERIC") CsvImportType type) {
		String csv = csvImportService.template(type);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType("text/csv"));
		headers.setContentDisposition(ContentDisposition.attachment().filename(type.name().toLowerCase() + "-template.csv").build());
		return ResponseEntity.ok().headers(headers).body(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}
}
