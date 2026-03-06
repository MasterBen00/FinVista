package com.beniamin.finvista.notification;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {
	Optional<NotificationPreference> findByUser_Id(UUID userId);
}
