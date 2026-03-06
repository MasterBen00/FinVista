package com.beniamin.finvista.account;

import com.beniamin.finvista.account.dto.AccountRequest;
import com.beniamin.finvista.account.dto.AccountResponse;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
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
public class AccountService {
	private final AccountWalletRepository accountWalletRepository;
	private final AppUserRepository appUserRepository;
	private final TransactionRepository transactionRepository;

	@Transactional(readOnly = true)
	public List<AccountResponse> list(Authentication authentication) {
		UUID userId = userId(authentication);
		List<AccountWallet> accounts = accountWalletRepository.findByUser_IdOrderByCreatedAtDesc(userId);
		Map<UUID, BigDecimal> balances = computeBalances(userId, accounts);
		return accounts.stream().map(a -> toResponse(a, balances.getOrDefault(a.getId(), a.getOpeningBalance()))).toList();
	}

	@Transactional
	public AccountResponse create(Authentication authentication, AccountRequest request) {
		AppUser user = user(authentication);
		AccountWallet entity = new AccountWallet();
		entity.setUser(user);
		apply(entity, request);
		if (request.isDefault()) {
			clearDefault(user.getId());
		}
		AccountWallet saved = accountWalletRepository.save(entity);
		return toResponse(saved, saved.getOpeningBalance());
	}

	@Transactional
	public AccountResponse update(Authentication authentication, UUID id, AccountRequest request) {
		UUID userId = userId(authentication);
		AccountWallet entity = accountWalletRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found"));
		apply(entity, request);
		if (request.isDefault()) {
			clearDefault(userId);
			entity.setDefault(true);
		}
		AccountWallet saved = accountWalletRepository.save(entity);
		Map<UUID, BigDecimal> balances = computeBalances(userId, List.of(saved));
		return toResponse(saved, balances.getOrDefault(saved.getId(), saved.getOpeningBalance()));
	}

	@Transactional
	public void delete(Authentication authentication, UUID id) {
		UUID userId = userId(authentication);
		AccountWallet entity = accountWalletRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found"));
		accountWalletRepository.delete(entity);
	}

	@Transactional(readOnly = true)
	public AccountWallet findOwnedAccount(UUID userId, UUID accountId) {
		return accountWalletRepository.findByIdAndUser_Id(accountId, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "ACCOUNT_NOT_FOUND", "Account not found"));
	}

	@Transactional(readOnly = true)
	public AccountWallet defaultAccount(UUID userId) {
		return accountWalletRepository.findFirstByUser_IdAndIsDefaultTrue(userId).orElse(null);
	}

	@Transactional
	public AccountWallet findOrCreateByName(UUID userId, String accountName, String currency) {
		if (accountName == null || accountName.isBlank()) {
			return null;
		}
		return accountWalletRepository.findByUser_IdAndNameIgnoreCase(userId, accountName.trim()).orElseGet(() -> {
			AppUser user = appUserRepository.findById(userId)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
			AccountWallet wallet = new AccountWallet();
			wallet.setUser(user);
			wallet.setName(accountName.trim());
			wallet.setType(AccountType.OTHER);
			wallet.setCurrency(currency == null || currency.isBlank() ? user.getDefaultCurrency() : currency.trim().toUpperCase());
			wallet.setOpeningBalance(BigDecimal.ZERO);
			wallet.setDefault(false);
			return accountWalletRepository.save(wallet);
		});
	}

	private void clearDefault(UUID userId) {
		accountWalletRepository.findByUser_IdOrderByCreatedAtDesc(userId).forEach(account -> {
			if (account.isDefault()) {
				account.setDefault(false);
				accountWalletRepository.save(account);
			}
		});
	}

	private void apply(AccountWallet entity, AccountRequest request) {
		entity.setName(request.name().trim());
		entity.setType(request.type());
		entity.setCurrency(request.currency().trim().toUpperCase());
		entity.setOpeningBalance(request.openingBalance());
		entity.setDefault(request.isDefault());
	}

	private AccountResponse toResponse(AccountWallet account, BigDecimal currentBalance) {
		return new AccountResponse(
			account.getId(),
			account.getName(),
			account.getType(),
			account.getCurrency(),
			account.getOpeningBalance(),
			currentBalance,
			account.isDefault(),
			account.getCreatedAt(),
			account.getUpdatedAt()
		);
	}

	private Map<UUID, BigDecimal> computeBalances(UUID userId, List<AccountWallet> accounts) {
		Map<UUID, BigDecimal> balances = new HashMap<>();
		for (AccountWallet account : accounts) {
			balances.put(account.getId(), account.getOpeningBalance());
		}
		LocalDate start = LocalDate.of(1970, 1, 1);
		LocalDate end = LocalDate.now().plusDays(1);
		List<TransactionEntry> txs = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(userId, start, end);
		for (TransactionEntry tx : txs) {
			if (tx.getAccount() != null && balances.containsKey(tx.getAccount().getId())) {
				UUID accountId = tx.getAccount().getId();
				balances.put(accountId, balances.get(accountId).add(deltaForSource(tx)));
			}
			if (tx.getToAccountWallet() != null && balances.containsKey(tx.getToAccountWallet().getId())) {
				UUID toId = tx.getToAccountWallet().getId();
				balances.put(toId, balances.get(toId).add(deltaForTarget(tx)));
			}
		}
		return balances;
	}

	private BigDecimal deltaForSource(TransactionEntry tx) {
		return switch (tx.getType()) {
			case INCOME -> tx.getAmount();
			case EXPENSE, TRANSFER -> tx.getAmount().negate();
		};
	}

	private BigDecimal deltaForTarget(TransactionEntry tx) {
		return tx.getType() == TransactionType.TRANSFER ? tx.getAmount() : BigDecimal.ZERO;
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
