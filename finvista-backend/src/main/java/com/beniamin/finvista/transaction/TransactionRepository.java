package com.beniamin.finvista.transaction;

import com.beniamin.finvista.dashboard.CategoryBreakdownRow;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<TransactionEntry, UUID>, JpaSpecificationExecutor<TransactionEntry> {
	@Query("""
		SELECT COALESCE(SUM(
			CASE
				WHEN t.type = com.beniamin.finvista.transaction.TransactionType.INCOME THEN t.amount
				WHEN t.type = com.beniamin.finvista.transaction.TransactionType.EXPENSE THEN -t.amount
				ELSE 0
			END
		), 0)
		FROM TransactionEntry t
		WHERE t.user.id = :userId
		""")
	BigDecimal netBalance(@Param("userId") UUID userId);

	@Query("""
		SELECT COALESCE(SUM(
			CASE
				WHEN t.type = com.beniamin.finvista.transaction.TransactionType.INCOME THEN t.amount
				ELSE 0
			END
		), 0)
		FROM TransactionEntry t
		WHERE t.user.id = :userId AND t.transactionDate BETWEEN :fromDate AND :toDate
		""")
	BigDecimal incomeInRange(@Param("userId") UUID userId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

	@Query("""
		SELECT COALESCE(SUM(
			CASE
				WHEN t.type = com.beniamin.finvista.transaction.TransactionType.EXPENSE THEN t.amount
				ELSE 0
			END
		), 0)
		FROM TransactionEntry t
		WHERE t.user.id = :userId AND t.transactionDate BETWEEN :fromDate AND :toDate
		""")
	BigDecimal expenseInRange(@Param("userId") UUID userId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

	List<TransactionEntry> findTop15ByUserIdOrderByTransactionDateDescCreatedAtDesc(UUID userId);

	@Query("""
		SELECT t.category AS category, COALESCE(SUM(t.amount), 0) AS total
		FROM TransactionEntry t
		WHERE t.user.id = :userId
			AND t.type = com.beniamin.finvista.transaction.TransactionType.EXPENSE
			AND t.transactionDate BETWEEN :fromDate AND :toDate
		GROUP BY t.category
		ORDER BY SUM(t.amount) DESC
		""")
	List<CategoryBreakdownRow> expenseCategoryBreakdown(
		@Param("userId") UUID userId,
		@Param("fromDate") LocalDate fromDate,
		@Param("toDate") LocalDate toDate
	);

	List<TransactionEntry> findByUserIdAndTransactionDateBetweenOrderByTransactionDateAsc(UUID userId, LocalDate fromDate, LocalDate toDate);

	List<TransactionEntry> findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
		UUID userId,
		LocalDate fromDate,
		LocalDate toDate
	);

	List<TransactionEntry> findByUserIdOrderByTransactionDateDescCreatedAtDesc(UUID userId);

	boolean existsByUser_Id(UUID userId);

	long countByUser_Id(UUID userId);

	List<TransactionEntry> findByUser_IdInAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(
		List<UUID> userIds,
		LocalDate fromDate,
		LocalDate toDate
	);

	List<TransactionEntry> findByUser_IdInAndTransactionDateBetweenOrderByTransactionDateAsc(
		List<UUID> userIds,
		LocalDate fromDate,
		LocalDate toDate
	);

	long countByTransactionDateBetween(LocalDate fromDate, LocalDate toDate);

	@Query("""
		select max(t.transactionDate)
		from TransactionEntry t
		where t.user.id = :userId
		""")
	LocalDate lastTransactionDate(@Param("userId") UUID userId);

	@Query("""
		select distinct t.transactionDate
		from TransactionEntry t
		where t.user.id = :userId
		and t.transactionDate between :fromDate and :toDate
		order by t.transactionDate desc
		""")
	List<LocalDate> distinctTransactionDatesInRange(
		@Param("userId") UUID userId,
		@Param("fromDate") LocalDate fromDate,
		@Param("toDate") LocalDate toDate
	);

	boolean existsByUser_IdAndTransactionDateBetween(UUID userId, LocalDate fromDate, LocalDate toDate);
}
