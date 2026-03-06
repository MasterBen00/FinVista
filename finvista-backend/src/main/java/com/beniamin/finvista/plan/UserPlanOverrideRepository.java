package com.beniamin.finvista.plan;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPlanOverrideRepository extends JpaRepository<UserPlanOverride, UUID> {
	Optional<UserPlanOverride> findByUserId(UUID userId);
}
