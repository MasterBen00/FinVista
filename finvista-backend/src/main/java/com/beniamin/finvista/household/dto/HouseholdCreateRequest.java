package com.beniamin.finvista.household.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HouseholdCreateRequest(
	@NotBlank @Size(max = 120) String name
) {
}
