package com.beniamin.finvista.goal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, UUID> {
	List<SavingsGoal> findByUser_IdOrderByCreatedAtDesc(UUID userId);

	Optional<SavingsGoal> findByIdAndUser_Id(UUID id, UUID userId);
}
