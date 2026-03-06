package com.beniamin.finvista.budget;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetPlanRepository extends JpaRepository<BudgetPlan, UUID> {
	List<BudgetPlan> findByUser_IdOrderByYearDescMonthDescCategoryAsc(UUID userId);

	List<BudgetPlan> findByUser_IdAndYearAndMonthOrderByCategoryAsc(UUID userId, Integer year, Integer month);

	List<BudgetPlan> findByUser_IdInAndYearAndMonthOrderByCategoryAsc(List<UUID> userIds, Integer year, Integer month);

	Optional<BudgetPlan> findByIdAndUser_Id(UUID id, UUID userId);
}
