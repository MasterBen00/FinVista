package com.beniamin.finvista.auth.session;

import java.util.Optional;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenSessionRepository extends JpaRepository<RefreshTokenSession, UUID> {
	Optional<RefreshTokenSession> findByIdAndRevokedAtIsNull(UUID id);
	List<RefreshTokenSession> findByUser_IdAndRevokedAtIsNull(UUID userId);
}
