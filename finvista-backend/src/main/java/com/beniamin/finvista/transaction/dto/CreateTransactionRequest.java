package com.beniamin.finvista.transaction.dto;

import com.beniamin.finvista.transaction.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateTransactionRequest(
	@NotNull TransactionType type,
	@NotNull @DecimalMin(value = "0.01") BigDecimal amount,
	@NotBlank @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter code") String currency,
	@NotBlank @Size(max = 60) String category,
	@Size(max = 255) String description,
	@Size(max = 2000) String notes,
	@Size(max = 500) String receiptUrl,
	@Size(max = 60) String fromAccount,
	@Size(max = 60) String toAccount,
	UUID accountId,
	UUID toAccountId,
	@NotNull LocalDate transactionDate
) {
}
