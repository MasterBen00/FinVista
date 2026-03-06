package com.beniamin.finvista.admin.dto;

import java.util.List;

public record AdminPageResponse<T>(
	List<T> items,
	long totalElements,
	int totalPages,
	int page,
	int size
) {
}
