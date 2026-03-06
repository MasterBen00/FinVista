package com.beniamin.finvista.currency;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExchangeRateSnapshotRepository extends JpaRepository<ExchangeRateSnapshot, UUID> {
	@EntityGraph(attributePaths = "items")
	Optional<ExchangeRateSnapshot> findFirstByBaseCurrencyAndRateDateLessThanEqualOrderByRateDateDesc(
		String baseCurrency,
		LocalDate rateDate
	);

	Optional<ExchangeRateSnapshot> findFirstByBaseCurrencyOrderByRateDateDesc(String baseCurrency);

	boolean existsByBaseCurrencyAndRateDate(String baseCurrency, LocalDate rateDate);
}
