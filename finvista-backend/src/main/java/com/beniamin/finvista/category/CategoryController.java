package com.beniamin.finvista.category;

import com.beniamin.finvista.category.dto.CategoryResponse;
import com.beniamin.finvista.category.dto.CreateCategoryRequest;
import com.beniamin.finvista.category.dto.UpdateCategoryRequest;
import com.beniamin.finvista.transaction.TransactionType;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {
	private final CategoryService categoryService;

	@GetMapping
	public ResponseEntity<List<CategoryResponse>> list(
		Authentication authentication,
		@RequestParam(required = false) TransactionType type
	) {
		return ResponseEntity.ok(categoryService.list(authentication, type));
	}

	@PostMapping
	public ResponseEntity<CategoryResponse> create(Authentication authentication, @Valid @RequestBody CreateCategoryRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(authentication, request));
	}

	@PutMapping("/{id}")
	public ResponseEntity<CategoryResponse> update(
		Authentication authentication,
		@PathVariable UUID id,
		@Valid @RequestBody UpdateCategoryRequest request
	) {
		return ResponseEntity.ok(categoryService.update(authentication, id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
		categoryService.delete(authentication, id);
		return ResponseEntity.noContent().build();
	}
}
