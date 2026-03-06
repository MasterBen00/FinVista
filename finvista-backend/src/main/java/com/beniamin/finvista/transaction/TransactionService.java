package com.beniamin.finvista.transaction;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.transaction.dto.CreateTransactionRequest;
import com.beniamin.finvista.transaction.dto.TransactionPageResponse;
import com.beniamin.finvista.transaction.dto.TransactionResponse;
import com.beniamin.finvista.transaction.dto.UpdateTransactionRequest;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransactionService {
	private final TransactionRepository transactionRepository;
	private final AppUserRepository appUserRepository;
	private final TransactionMapper transactionMapper;

	@Transactional(readOnly = true)
	public TransactionPageResponse list(
		Authentication authentication,
		TransactionType type,
		String category,
		LocalDate dateFrom,
		LocalDate dateTo,
		Integer month,
		Integer year,
		String search,
		int page,
		int size
	) {
		validateFilters(month, year, page, size);
		UUID userId = requirePrincipal(authentication).id();
		LocalDate effectiveDateFrom = dateFrom;
		LocalDate effectiveDateTo = dateTo;
		if (year != null) {
			LocalDate yearStart = LocalDate.of(year, 1, 1);
			LocalDate yearEnd = LocalDate.of(year, 12, 31);
			effectiveDateFrom = maxDate(effectiveDateFrom, yearStart);
			effectiveDateTo = minDate(effectiveDateTo, yearEnd);
		}
		if (month != null) {
			YearMonth yearMonth = YearMonth.of(year, month);
			LocalDate monthStart = yearMonth.atDay(1);
			LocalDate monthEnd = yearMonth.atEndOfMonth();
			effectiveDateFrom = maxDate(effectiveDateFrom, monthStart);
			effectiveDateTo = minDate(effectiveDateTo, monthEnd);
		}
		if (effectiveDateFrom != null && effectiveDateTo != null && effectiveDateFrom.isAfter(effectiveDateTo)) {
			return new TransactionPageResponse(java.util.List.of(), 0, 0, page, size);
		}
		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate", "createdAt"));
		String normalizedCategory = emptyToNull(category);
		String normalizedSearch = emptyToNull(search);
		Specification<TransactionEntry> spec = byUserId(userId);
		spec = andIfPresent(spec, byType(type));
		spec = andIfPresent(spec, byCategory(normalizedCategory));
		spec = andIfPresent(spec, byDateFrom(effectiveDateFrom));
		spec = andIfPresent(spec, byDateTo(effectiveDateTo));
		spec = andIfPresent(spec, bySearch(normalizedSearch));
		Page<TransactionEntry> results = transactionRepository.findAll(spec, pageable);
		return new TransactionPageResponse(
			results.getContent().stream().map(transactionMapper::toResponse).toList(),
			results.getTotalElements(),
			results.getTotalPages(),
			results.getNumber(),
			results.getSize()
		);
	}

	@Transactional(readOnly = true)
	public TransactionResponse get(Authentication authentication, UUID id) {
		TransactionEntry entry = findOwnedTransaction(authentication, id);
		return transactionMapper.toResponse(entry);
	}

	@Transactional
	public TransactionResponse create(Authentication authentication, CreateTransactionRequest request) {
		AppUser user = requireUser(authentication);
		validateTransferAccounts(request.type(), request.fromAccount(), request.toAccount());
		TransactionEntry entry = transactionMapper.toEntity(request);
		entry.setUser(user);
		return transactionMapper.toResponse(transactionRepository.save(entry));
	}

	@Transactional
	public TransactionResponse update(Authentication authentication, UUID id, UpdateTransactionRequest request) {
		TransactionEntry entry = findOwnedTransaction(authentication, id);
		validateTransferAccounts(request.type(), request.fromAccount(), request.toAccount());
		transactionMapper.update(entry, request);
		return transactionMapper.toResponse(transactionRepository.save(entry));
	}

	@Transactional
	public void delete(Authentication authentication, UUID id) {
		TransactionEntry entry = findOwnedTransaction(authentication, id);
		transactionRepository.delete(entry);
	}

	private void validateFilters(Integer month, Integer year, int page, int size) {
		if (month != null && (month < 1 || month > 12)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Month must be between 1 and 12");
		}
		if (month != null && year == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is required when month is provided");
		}
		if (year != null && (year < 1970 || year > 2200)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Year is out of range");
		}
		if (page < 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Page must be non-negative");
		}
		if (size < 1 || size > 100) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Size must be between 1 and 100");
		}
	}

	private TransactionEntry findOwnedTransaction(Authentication authentication, UUID id) {
		UUID userId = requirePrincipal(authentication).id();
		TransactionEntry entry = transactionRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND", "Transaction not found"));
		if (!entry.getUser().getId().equals(userId)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND", "Transaction not found");
		}
		return entry;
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

	private String emptyToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private Specification<TransactionEntry> byUserId(UUID userId) {
		return (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
	}

	private Specification<TransactionEntry> byType(TransactionType type) {
		if (type == null) {
			return null;
		}
		return (root, query, cb) -> cb.equal(root.get("type"), type);
	}

	private Specification<TransactionEntry> byCategory(String category) {
		if (category == null) {
			return null;
		}
		return (root, query, cb) -> cb.equal(cb.lower(root.get("category")), category.toLowerCase());
	}

	private Specification<TransactionEntry> byDateFrom(LocalDate dateFrom) {
		if (dateFrom == null) {
			return null;
		}
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("transactionDate"), dateFrom);
	}

	private Specification<TransactionEntry> byDateTo(LocalDate dateTo) {
		if (dateTo == null) {
			return null;
		}
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("transactionDate"), dateTo);
	}

	private Specification<TransactionEntry> bySearch(String search) {
		if (search == null) {
			return null;
		}
		String pattern = "%" + search.toLowerCase() + "%";
		return (root, query, cb) -> cb.or(
			cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern),
			cb.like(cb.lower(cb.coalesce(root.get("notes"), "")), pattern)
		);
	}

	private LocalDate maxDate(LocalDate left, LocalDate right) {
		if (left == null) {
			return right;
		}
		return left.isAfter(right) ? left : right;
	}

	private LocalDate minDate(LocalDate left, LocalDate right) {
		if (left == null) {
			return right;
		}
		return left.isBefore(right) ? left : right;
	}

	private Specification<TransactionEntry> andIfPresent(
		Specification<TransactionEntry> base,
		Specification<TransactionEntry> candidate
	) {
		if (candidate == null) {
			return base;
		}
		return base.and(candidate);
	}

	private void validateTransferAccounts(TransactionType type, String fromAccount, String toAccount) {
		if (type != TransactionType.TRANSFER) {
			return;
		}
		String from = fromAccount == null ? "" : fromAccount.trim();
		String to = toAccount == null ? "" : toAccount.trim();
		if (from.isBlank() || to.isBlank()) {
			throw new ApiException(
				HttpStatus.BAD_REQUEST,
				"VALIDATION_ERROR",
				"Transfer transactions require both fromAccount and toAccount"
			);
		}
		if (from.equalsIgnoreCase(to)) {
			throw new ApiException(
				HttpStatus.BAD_REQUEST,
				"VALIDATION_ERROR",
				"fromAccount and toAccount must be different for transfer"
			);
		}
	}
}
