package com.beniamin.finvista.importer.dto;

import java.util.List;

public record CsvImportResponse(
	int importedCount,
	List<String> errors
) {
}
