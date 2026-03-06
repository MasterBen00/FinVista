package com.beniamin.finvista.household;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HouseholdRepository extends JpaRepository<Household, UUID> {
	List<Household> findByOwnerUser_IdOrderByCreatedAtDesc(UUID ownerUserId);

	Optional<Household> findByIdAndOwnerUser_Id(UUID householdId, UUID ownerUserId);

	long countBy();
}
