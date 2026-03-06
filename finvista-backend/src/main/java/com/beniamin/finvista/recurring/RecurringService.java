package com.beniamin.finvista.recurring;

import com.beniamin.finvista.account.AccountService;
import com.beniamin.finvista.account.AccountWallet;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.notification.NotificationService;
import com.beniamin.finvista.notification.NotificationType;
import com.beniamin.finvista.recurring.dto.RecurringRequest;
import com.beniamin.finvista.recurring.dto.RecurringResponse;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecurringService {
	private final RecurringTransactionRepository recurringTransactionRepository;
	private final AppUserRepository appUserRepository;
	private final AccountService accountService;
	private final TransactionRepository transactionRepository;
	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public List<RecurringResponse> list(Authentication authentication) {
		UUID userId = userId(authentication);
		return recurringTransactionRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
	}

	@Transactional
	public RecurringResponse create(Authentication authentication, RecurringRequest request) {
		AppUser user = user(authentication);
		RecurringTransaction item = new RecurringTransaction();
		item.setUser(user);
		apply(item, user.getId(), request);
		return toResponse(recurringTransactionRepository.save(item));
	}

	@Transactional
	public RecurringResponse update(Authentication authentication, UUID id, RecurringRequest request) {
		UUID userId = userId(authentication);
		RecurringTransaction item = recurringTransactionRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURRING_NOT_FOUND", "Recurring item not found"));
		apply(item, userId, request);
		return toResponse(recurringTransactionRepository.save(item));
	}

	@Transactional
	public void delete(Authentication authentication, UUID id) {
		UUID userId = userId(authentication);
		RecurringTransaction item = recurringTransactionRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURRING_NOT_FOUND", "Recurring item not found"));
		recurringTransactionRepository.delete(item);
	}

	@Transactional
	public List<RecurringResponse> runDueForUser(Authentication authentication) {
		UUID userId = userId(authentication);
		runDueForUserId(userId);
		return recurringTransactionRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
	}

	@Scheduled(cron = "${app.recurring.sync-cron:0 5 0 * * *}")
	@Transactional
	public void runDueScheduler() {
		List<RecurringTransaction> due = recurringTransactionRepository.findByActiveTrueAndNextRunDateLessThanEqual(LocalDate.now());
		for (RecurringTransaction item : due) {
			runSingle(item);
		}
	}

	@Transactional
	void runDueForUserId(UUID userId) {
		List<RecurringTransaction> due = recurringTransactionRepository.findByActiveTrueAndNextRunDateLessThanEqual(LocalDate.now());
		for (RecurringTransaction item : due) {
			if (item.getUser().getId().equals(userId)) {
				runSingle(item);
			}
		}
	}

	private void runSingle(RecurringTransaction recurring) {
		LocalDate today = LocalDate.now();
		List<TransactionEntry> created = new ArrayList<>();
		while (recurring.isActive() && !recurring.getNextRunDate().isAfter(today)) {
			TransactionEntry tx = new TransactionEntry();
			tx.setUser(recurring.getUser());
			tx.setType(recurring.getType());
			tx.setAmount(recurring.getAmount());
			tx.setCurrency(recurring.getCurrency());
			tx.setCategory(recurring.getCategory());
			tx.setDescription(recurring.getDescription());
			tx.setNotes(recurring.getNotes());
			tx.setAccount(recurring.getAccount());
			tx.setToAccountWallet(recurring.getToAccount());
			tx.setFromAccount(recurring.getAccount() == null ? null : recurring.getAccount().getName());
			tx.setToAccount(recurring.getToAccount() == null ? null : recurring.getToAccount().getName());
			tx.setTransactionDate(recurring.getNextRunDate());
			created.add(transactionRepository.save(tx));
			recurring.setLastRunAt(Instant.now());
			recurring.setNextRunDate(nextDate(recurring.getFrequency(), recurring.getNextRunDate()));
		}
		recurringTransactionRepository.save(recurring);
		if (!created.isEmpty()) {
			notificationService.push(
				recurring.getUser().getId(),
				NotificationType.RECURRING_APPLIED,
				"Recurring applied",
				"Applied " + created.size() + " recurring transaction(s) for " + recurring.getCategory()
			);
		}
	}

	private LocalDate nextDate(RecurringFrequency frequency, LocalDate date) {
		return switch (frequency) {
			case DAILY -> date.plusDays(1);
			case WEEKLY -> date.plusWeeks(1);
			case MONTHLY -> date.plusMonths(1);
		};
	}

	private void apply(RecurringTransaction target, UUID userId, RecurringRequest request) {
		AccountWallet source = request.accountId() == null ? null : accountService.findOwnedAccount(userId, request.accountId());
		AccountWallet dest = request.toAccountId() == null ? null : accountService.findOwnedAccount(userId, request.toAccountId());
		if (request.type().name().equals("TRANSFER")) {
			if (source == null || dest == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Transfer recurrence requires source and destination accounts");
			}
		}
		target.setType(request.type());
		target.setAmount(request.amount());
		target.setCurrency(request.currency().trim().toUpperCase());
		target.setCategory(request.category().trim());
		target.setDescription(request.description() == null ? null : request.description().trim());
		target.setNotes(request.notes() == null ? null : request.notes().trim());
		target.setAccount(source);
		target.setToAccount(dest);
		target.setFrequency(request.frequency());
		target.setNextRunDate(request.nextRunDate());
		target.setActive(request.active());
	}

	private RecurringResponse toResponse(RecurringTransaction item) {
		return new RecurringResponse(
			item.getId(),
			item.getType(),
			item.getAmount(),
			item.getCurrency(),
			item.getCategory(),
			item.getDescription(),
			item.getNotes(),
			item.getAccount() == null ? null : item.getAccount().getId(),
			item.getToAccount() == null ? null : item.getToAccount().getId(),
			item.getFrequency(),
			item.getNextRunDate(),
			item.isActive(),
			item.getLastRunAt(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}

	private AppUser user(Authentication authentication) {
		UUID userId = userId(authentication);
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}
}
