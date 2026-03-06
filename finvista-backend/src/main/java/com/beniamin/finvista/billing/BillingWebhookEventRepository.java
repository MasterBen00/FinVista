package com.beniamin.finvista.billing;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingWebhookEventRepository extends JpaRepository<BillingWebhookEvent, UUID> {
	Optional<BillingWebhookEvent> findByProviderAndEventId(String provider, String eventId);

	long deleteByReceivedAtBefore(Instant cutoff);
}
