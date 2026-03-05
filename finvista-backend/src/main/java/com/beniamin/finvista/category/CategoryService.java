package com.beniamin.finvista.category;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.category.dto.CategoryResponse;
import com.beniamin.finvista.category.dto.CreateCategoryRequest;
import com.beniamin.finvista.category.dto.UpdateCategoryRequest;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryService {
	private final CategoryRepository categoryRepository;
	private final AppUserRepository appUserRepository;
	private final CategoryMapper categoryMapper;

	@Transactional(readOnly = true)
	public List<CategoryResponse> list(Authentication authentication, TransactionType type) {
		UUID userId = requirePrincipal(authentication).id();
		List<Category> categories = type == null
			? categoryRepository.findByUserIdOrUserIsNullOrderByTypeAscNameAsc(userId)
			: categoryRepository.findByTypeAndUserIdOrTypeAndUserIsNullOrderByNameAsc(type, userId, type);
		return categories.stream().map(categoryMapper::toResponse).toList();
	}

	@Transactional
	public CategoryResponse create(Authentication authentication, CreateCategoryRequest request) {
		AppUser user = requireUser(authentication);
		ensureUniqueNameForUser(user.getId(), request.name(), request.type(), null);
		Category category = categoryMapper.toEntity(request);
		category.setUser(user);
		category.setDefaultCategory(false);
		return categoryMapper.toResponse(categoryRepository.save(category));
	}

	@Transactional
	public CategoryResponse update(Authentication authentication, UUID id, UpdateCategoryRequest request) {
		UUID userId = requirePrincipal(authentication).id();
		Category category = categoryRepository.findByIdAndUserId(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
		ensureUniqueNameForUser(userId, request.name(), request.type(), category.getId());
		categoryMapper.update(category, request);
		return categoryMapper.toResponse(categoryRepository.save(category));
	}

	@Transactional
	public void delete(Authentication authentication, UUID id) {
		UUID userId = requirePrincipal(authentication).id();
		Category category = categoryRepository.findByIdAndUserId(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
		categoryRepository.delete(category);
	}

	private void ensureUniqueNameForUser(UUID userId, String name, TransactionType type, UUID currentId) {
		categoryRepository.findByUserIdAndNameIgnoreCaseAndType(userId, name.trim(), type)
			.ifPresent(existing -> {
				if (currentId == null || !existing.getId().equals(currentId)) {
					throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_EXISTS", "You already have a category with this name and type");
				}
			});
	}

	private AppUser requireUser(Authentication authentication) {
		UserPrincipal principal = requirePrincipal(authentication);
		return appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private UserPrincipal requirePrincipal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}
}
