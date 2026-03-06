package com.beniamin.finvista.recurring;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringTransactionRepository extends JpaRepository<RecurringTransaction, UUID> {
	List<RecurringTransaction> findByUser_IdOrderByCreatedAtDesc(UUID userId);

	Optional<RecurringTransaction> findByIdAndUser_Id(UUID id, UUID userId);

	List<RecurringTransaction> findByActiveTrueAndNextRunDateLessThanEqual(LocalDate date);
}
