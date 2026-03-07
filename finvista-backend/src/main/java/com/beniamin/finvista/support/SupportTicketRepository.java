package com.beniamin.finvista.support;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {
	List<SupportTicket> findByUser_IdOrderByCreatedAtDesc(UUID userId);
	Page<SupportTicket> findByStatusOrderByCreatedAtDesc(SupportTicketStatus status, Pageable pageable);
	Page<SupportTicket> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
