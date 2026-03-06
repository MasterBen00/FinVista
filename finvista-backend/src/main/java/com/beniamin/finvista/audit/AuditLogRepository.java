package com.beniamin.finvista.audit;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, java.util.UUID> {
	long deleteByCreatedAtBefore(Instant cutoff);
}
