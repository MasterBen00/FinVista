package com.beniamin.finvista.report;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportScheduleRepository extends JpaRepository<ReportSchedule, UUID> {
	List<ReportSchedule> findByUser_IdOrderByCreatedAtDesc(UUID userId);

	Optional<ReportSchedule> findByIdAndUser_Id(UUID id, UUID userId);

	List<ReportSchedule> findByActiveIsTrueAndNextRunAtBefore(Instant dueAt);

	long countByUser_IdAndActiveTrue(UUID userId);
}
