package com.beniamin.finvista.budget;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;

public interface BudgetPlanRepository extends JpaRepository<BudgetPlan, UUID> {
	List<BudgetPlan> findByUser_IdOrderByYearDescMonthDescCategoryAsc(UUID userId);

	List<BudgetPlan> findByUser_IdAndYearAndMonthOrderByCategoryAsc(UUID userId, Integer year, Integer month);

	boolean existsByUser_Id(UUID userId);

	List<BudgetPlan> findByUser_IdInAndYearAndMonthOrderByCategoryAsc(List<UUID> userIds, Integer year, Integer month);

	Optional<BudgetPlan> findByIdAndUser_Id(UUID id, UUID userId);

	Optional<BudgetPlan> findByUser_IdAndYearAndMonthAndCategoryIgnoreCase(UUID userId, Integer year, Integer month, String category);

	@Query(
		value = """
			SELECT
				t.category AS category,
				ROUND(AVG(t.month_total) * 1.10, 2) AS suggestedAmount,
				MAX(t.currency) AS currency
			FROM (
				SELECT
					category,
					currency,
					date_trunc('month', transaction_date) AS month_bucket,
					SUM(amount) AS month_total
				FROM transaction_entry
				WHERE user_id = :userId
					AND type = 'EXPENSE'
					AND transaction_date BETWEEN :fromDate AND :toDate
				GROUP BY category, currency, date_trunc('month', transaction_date)
			) t
			GROUP BY t.category
			ORDER BY suggestedAmount DESC
			LIMIT 12
			""",
		nativeQuery = true
	)
	List<BudgetRecommendationRow> recommendFromRecentExpenseHistory(
		@Param("userId") UUID userId,
		@Param("fromDate") LocalDate fromDate,
		@Param("toDate") LocalDate toDate
	);
}
