package com.beniamin.finvista.billing;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingCheckoutSessionRepository extends JpaRepository<BillingCheckoutSession, UUID> {
	Optional<BillingCheckoutSession> findByIdAndUser_Id(UUID id, UUID userId);

	Optional<BillingCheckoutSession> findByProviderAndProviderSessionId(String provider, String providerSessionId);

	long deleteByCreatedAtBefore(Instant cutoff);
}
