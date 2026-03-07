package com.beniamin.finvista.notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationPushSubscriptionRepository extends JpaRepository<NotificationPushSubscription, UUID> {
	List<NotificationPushSubscription> findByUser_IdAndActiveTrueOrderByCreatedAtDesc(UUID userId);
	Optional<NotificationPushSubscription> findByUser_IdAndEndpoint(UUID userId, String endpoint);
}
