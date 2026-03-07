package com.beniamin.finvista.household;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, UUID> {
	List<HouseholdMember> findByHousehold_IdOrderByCreatedAtAsc(UUID householdId);

	List<HouseholdMember> findByUser_IdOrderByCreatedAtDesc(UUID userId);

	Optional<HouseholdMember> findByHousehold_IdAndUser_Id(UUID householdId, UUID userId);

	long countByHousehold_Id(UUID householdId);
}
