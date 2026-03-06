package com.beniamin.finvista.notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppNotificationRepository extends JpaRepository<AppNotification, UUID> {
	List<AppNotification> findTop100ByUser_IdOrderByCreatedAtDesc(UUID userId);

	Optional<AppNotification> findByIdAndUser_Id(UUID id, UUID userId);
}
