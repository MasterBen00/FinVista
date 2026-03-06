package com.beniamin.finvista.recurring.dto;

import com.beniamin.finvista.recurring.RecurringFrequency;
import com.beniamin.finvista.transaction.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecurringRequest(
	@NotNull TransactionType type,
	@NotNull @DecimalMin("0.01") BigDecimal amount,
	@NotBlank @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
	@NotBlank @Size(max = 60) String category,
	@Size(max = 255) String description,
	@Size(max = 2000) String notes,
	UUID accountId,
	UUID toAccountId,
	@NotNull RecurringFrequency frequency,
	@NotNull LocalDate nextRunDate,
	boolean active
) {
}
