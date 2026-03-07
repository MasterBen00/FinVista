package com.beniamin.finvista.transaction;

import com.beniamin.finvista.transaction.dto.CreateTransactionRequest;
import com.beniamin.finvista.transaction.dto.TransactionResponse;
import com.beniamin.finvista.transaction.dto.UpdateTransactionRequest;
import java.util.Locale;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface TransactionMapper {
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "user", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "account", ignore = true)
	@Mapping(target = "toAccountWallet", ignore = true)
	TransactionEntry toEntity(CreateTransactionRequest request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "user", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "account", ignore = true)
	@Mapping(target = "toAccountWallet", ignore = true)
	void update(@MappingTarget TransactionEntry target, UpdateTransactionRequest request);

	@Mapping(target = "accountId", expression = "java(entity.getAccount() == null ? null : entity.getAccount().getId())")
	@Mapping(target = "toAccountId", expression = "java(entity.getToAccountWallet() == null ? null : entity.getToAccountWallet().getId())")
	TransactionResponse toResponse(TransactionEntry entity);

	@AfterMapping
	default void normalizeCurrency(@MappingTarget TransactionEntry target) {
		if (target.getCurrency() != null) {
			target.setCurrency(target.getCurrency().trim().toUpperCase(Locale.ROOT));
		}
		if (target.getCategory() != null) {
			target.setCategory(target.getCategory().trim());
		}
		if (target.getDescription() != null) {
			target.setDescription(target.getDescription().trim());
		}
		if (target.getNotes() != null) {
			target.setNotes(target.getNotes().trim());
		}
		if (target.getReceiptUrl() != null) {
			target.setReceiptUrl(target.getReceiptUrl().trim());
		}
		if (target.getFromAccount() != null) {
			target.setFromAccount(target.getFromAccount().trim());
		}
		if (target.getToAccount() != null) {
			target.setToAccount(target.getToAccount().trim());
		}
	}
}
