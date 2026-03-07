package com.beniamin.finvista.support;

import java.util.List;
import java.util.UUID;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {
	List<SupportTicket> findByUser_IdOrderByCreatedAtDesc(UUID userId);
	Page<SupportTicket> findByStatusOrderByCreatedAtDesc(SupportTicketStatus status, Pageable pageable);
	Page<SupportTicket> findAllByOrderByCreatedAtDesc(Pageable pageable);
	long countByUser_Id(UUID userId);
	long countByUser_IdAndStatusIn(UUID userId, Collection<SupportTicketStatus> statuses);
	long countByStatus(SupportTicketStatus status);
	long countBySlaDueAtBeforeAndStatusIn(java.time.Instant before, java.util.Collection<SupportTicketStatus> statuses);
	List<SupportTicket> findBySlaDueAtBeforeAndStatusInAndSlaBreachAlertedAtIsNull(
		java.time.Instant before,
		java.util.Collection<SupportTicketStatus> statuses
	);

	@Query("""
		select t from SupportTicket t
		where (:status is null or t.status = :status)
		and (:priority is null or t.priority = :priority)
		and (:assignedEmail is null or lower(t.assignedAdminEmail) = :assignedEmail)
		order by t.createdAt desc
		""")
	Page<SupportTicket> searchAdminNoSearch(
		@Param("status") SupportTicketStatus status,
		@Param("priority") SupportTicketPriority priority,
		@Param("assignedEmail") String assignedEmail,
		Pageable pageable
	);

	@Query("""
		select t from SupportTicket t
		where (:status is null or t.status = :status)
		and (:priority is null or t.priority = :priority)
		and (:assignedEmail is null or lower(t.assignedAdminEmail) = :assignedEmail)
		and (lower(t.subject) like :searchPattern
			or lower(t.user.email) like :searchPattern
			or lower(t.user.fullName) like :searchPattern
			or lower(t.category) like :searchPattern)
		order by t.createdAt desc
		""")
	Page<SupportTicket> searchAdminWithSearch(
		@Param("status") SupportTicketStatus status,
		@Param("priority") SupportTicketPriority priority,
		@Param("assignedEmail") String assignedEmail,
		@Param("searchPattern") String searchPattern,
		Pageable pageable
	);

	@Query("""
		select t from SupportTicket t
		where t.user.id = :userId
		and (:status is null or t.status = :status)
		order by t.createdAt desc
		""")
	Page<SupportTicket> searchMineNoSearch(
		@Param("userId") UUID userId,
		@Param("status") SupportTicketStatus status,
		Pageable pageable
	);

	@Query("""
		select t from SupportTicket t
		where t.user.id = :userId
		and (:status is null or t.status = :status)
		and (lower(t.subject) like :searchPattern
			or lower(t.category) like :searchPattern)
		order by t.createdAt desc
		""")
	Page<SupportTicket> searchMineWithSearch(
		@Param("userId") UUID userId,
		@Param("status") SupportTicketStatus status,
		@Param("searchPattern") String searchPattern,
		Pageable pageable
	);
}
