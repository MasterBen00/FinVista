package com.beniamin.finvista.audit;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, java.util.UUID> {
	long deleteByCreatedAtBefore(Instant cutoff);
	List<AuditLog> findTop2000ByOrderByCreatedAtDesc();

	@Query("""
		select a from AuditLog a
		where (:status is null or a.status = :status)
		and (:action is null or lower(a.action) like lower(concat('%', :action, '%')))
		and (:actorEmail is null or lower(a.actorEmail) like lower(concat('%', :actorEmail, '%')))
		and (:search is null or lower(a.message) like lower(concat('%', :search, '%'))
			or lower(a.targetType) like lower(concat('%', :search, '%'))
			or lower(a.targetId) like lower(concat('%', :search, '%')))
		and (:fromAt is null or a.createdAt >= :fromAt)
		and (:toAt is null or a.createdAt <= :toAt)
		""")
	Page<AuditLog> search(
		@Param("status") AuditStatus status,
		@Param("action") String action,
		@Param("actorEmail") String actorEmail,
		@Param("search") String search,
		@Param("fromAt") Instant fromAt,
		@Param("toAt") Instant toAt,
		Pageable pageable
	);

	long countByActorUserIdAndActionInAndCreatedAtBetween(
		java.util.UUID actorUserId,
		java.util.Collection<String> actions,
		Instant fromAt,
		Instant toAt
	);

	List<AuditLog> findTop20ByTargetTypeAndTargetIdOrderByCreatedAtDesc(String targetType, String targetId);
	long countByActionAndCreatedAtBetween(String action, Instant fromAt, Instant toAt);
}
