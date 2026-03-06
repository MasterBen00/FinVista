package com.beniamin.finvista.account.dto;

import com.beniamin.finvista.account.AccountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AccountRequest(
	@NotBlank @Size(max = 80) String name,
	@NotNull AccountType type,
	@NotBlank @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
	@NotNull @DecimalMin(value = "0.00") BigDecimal openingBalance,
	boolean isDefault
) {
}
