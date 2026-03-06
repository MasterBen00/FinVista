package com.beniamin.finvista.email;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailDeliveryRepository extends JpaRepository<EmailDelivery, UUID> {
	Optional<EmailDelivery> findByProviderAndProviderMessageId(String provider, String providerMessageId);

	long deleteByCreatedAtBefore(Instant cutoff);

	long countByStatus(EmailDeliveryStatus status);
}
