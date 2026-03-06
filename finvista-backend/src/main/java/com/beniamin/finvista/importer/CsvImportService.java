package com.beniamin.finvista.importer;

import com.beniamin.finvista.account.AccountService;
import com.beniamin.finvista.account.AccountWallet;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.importer.dto.CsvImportResponse;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class CsvImportService {
	private final TransactionRepository transactionRepository;
	private final AppUserRepository appUserRepository;
	private final AccountService accountService;

	@Transactional
	public CsvImportResponse importCsv(Authentication authentication, CsvImportType type, MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "CSV file is required");
		}
		AppUser user = user(authentication);
		List<String> errors = new ArrayList<>();
		int imported = 0;
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
			String header = reader.readLine();
			if (header == null) {
				return new CsvImportResponse(0, List.of("Empty file"));
			}
			String line;
			int lineNo = 1;
			while ((line = reader.readLine()) != null) {
				lineNo++;
				try {
					String[] cols = split(line);
					TransactionEntry tx = switch (type) {
						case GENERIC -> parseGeneric(user, cols);
						case BKASH -> parseBkash(user, cols);
						case NAGAD -> parseNagad(user, cols);
					};
					transactionRepository.save(tx);
					imported++;
				} catch (Exception ex) {
					errors.add("Line " + lineNo + ": " + ex.getMessage());
				}
			}
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "CSV_IMPORT_FAILED", "Failed to parse CSV");
		}
		return new CsvImportResponse(imported, errors);
	}

	public String template(CsvImportType type) {
		return switch (type) {
			case GENERIC ->
				"date,type,category,amount,currency,description,notes,account,to_account\n" +
				"2026-03-01,EXPENSE,Food,120.50,BDT,Lunch,Cafeteria,Cash,\n";
			case BKASH ->
				"Date,Type,Amount,Details\n" +
				"2026-03-01,Cash Out,500.00,Groceries\n";
			case NAGAD ->
				"Date,Transaction,Amount,Remarks\n" +
				"2026-03-01,Payment,220.00,Ride fare\n";
		};
	}

	private TransactionEntry parseGeneric(AppUser user, String[] cols) {
		if (cols.length < 8) {
			throw new IllegalArgumentException("Expected at least 8 columns for generic CSV");
		}
		LocalDate date = LocalDate.parse(cols[0].trim());
		TransactionType type = TransactionType.valueOf(cols[1].trim().toUpperCase(Locale.ROOT));
		String category = cols[2].trim();
		BigDecimal amount = new BigDecimal(cols[3].trim());
		String currency = cols[4].trim().toUpperCase(Locale.ROOT);
		String description = value(cols, 5);
		String notes = value(cols, 6);
		String accountName = value(cols, 7);
		String toAccountName = value(cols, 8);

		AccountWallet source = accountService.findOrCreateByName(user.getId(), accountName, currency);
		AccountWallet target = accountService.findOrCreateByName(user.getId(), toAccountName, currency);
		return newTx(user, date, type, category, amount, currency, description, notes, source, target);
	}

	private TransactionEntry parseBkash(AppUser user, String[] cols) {
		if (cols.length < 4) {
			throw new IllegalArgumentException("Expected 4 columns for bKash CSV");
		}
		LocalDate date = LocalDate.parse(cols[0].trim());
		String typeLabel = cols[1].trim().toLowerCase(Locale.ROOT);
		TransactionType type = typeLabel.contains("in") || typeLabel.contains("receive") ? TransactionType.INCOME : TransactionType.EXPENSE;
		BigDecimal amount = new BigDecimal(cols[2].trim());
		String details = cols[3].trim();
		AccountWallet source = accountService.findOrCreateByName(user.getId(), "bKash", "BDT");
		return newTx(user, date, type, type == TransactionType.INCOME ? "Refund" : "Mobile Wallet", amount, "BDT", details, "Imported from bKash", source, null);
	}

	private TransactionEntry parseNagad(AppUser user, String[] cols) {
		if (cols.length < 4) {
			throw new IllegalArgumentException("Expected 4 columns for Nagad CSV");
		}
		LocalDate date = LocalDate.parse(cols[0].trim());
		String typeLabel = cols[1].trim().toLowerCase(Locale.ROOT);
		TransactionType type = typeLabel.contains("cash in") || typeLabel.contains("receive") ? TransactionType.INCOME : TransactionType.EXPENSE;
		BigDecimal amount = new BigDecimal(cols[2].trim());
		String remarks = cols[3].trim();
		AccountWallet source = accountService.findOrCreateByName(user.getId(), "Nagad", "BDT");
		return newTx(user, date, type, type == TransactionType.INCOME ? "Refund" : "Mobile Wallet", amount, "BDT", remarks, "Imported from Nagad", source, null);
	}

	private TransactionEntry newTx(
		AppUser user,
		LocalDate date,
		TransactionType type,
		String category,
		BigDecimal amount,
		String currency,
		String description,
		String notes,
		AccountWallet source,
		AccountWallet target
	) {
		TransactionEntry tx = new TransactionEntry();
		tx.setUser(user);
		tx.setTransactionDate(date);
		tx.setType(type);
		tx.setCategory(category);
		tx.setAmount(amount);
		tx.setCurrency(currency);
		tx.setDescription(description);
		tx.setNotes(notes);
		tx.setAccount(source);
		tx.setToAccountWallet(target);
		tx.setFromAccount(source == null ? null : source.getName());
		tx.setToAccount(target == null ? null : target.getName());
		return tx;
	}

	private String[] split(String line) {
		return line.split(",", -1);
	}

	private String value(String[] cols, int index) {
		if (index >= cols.length) {
			return "";
		}
		return cols[index] == null ? "" : cols[index].trim();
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
