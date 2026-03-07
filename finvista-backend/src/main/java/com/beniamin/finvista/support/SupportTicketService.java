package com.beniamin.finvista.support;

import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.support.dto.AdminSupportTicketResponse;
import com.beniamin.finvista.support.dto.CreateSupportTicketRequest;
import com.beniamin.finvista.support.dto.SupportTicketResponse;
import com.beniamin.finvista.support.dto.UpdateSupportTicketRequest;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SupportTicketService {
	private final SupportTicketRepository supportTicketRepository;
	private final AppUserRepository appUserRepository;
	private final AuditService auditService;

	@Transactional
	public SupportTicketResponse create(Authentication authentication, CreateSupportTicketRequest request) {
		AppUser user = resolveUser(authentication);
		SupportTicket ticket = new SupportTicket();
		ticket.setUser(user);
		ticket.setSubject(request.subject().trim());
		ticket.setCategory(request.category().trim().toUpperCase());
		ticket.setMessage(request.message().trim());
		ticket.setPriority(request.priority());
		ticket.setStatus(SupportTicketStatus.OPEN);
		SupportTicket saved = supportTicketRepository.save(ticket);
		auditService.log(
			user.getId(),
			user.getEmail(),
			"SUPPORT_TICKET_CREATED",
			"SUPPORT_TICKET",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Support ticket submitted",
			Map.of("category", saved.getCategory(), "priority", saved.getPriority().name())
		);
		return toUserResponse(saved);
	}

	@Transactional(readOnly = true)
	public List<SupportTicketResponse> mine(Authentication authentication) {
		AppUser user = resolveUser(authentication);
		return supportTicketRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
			.map(this::toUserResponse)
			.toList();
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<AdminSupportTicketResponse> adminList(SupportTicketStatus status, int page, int size) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<SupportTicket> result = status == null
			? supportTicketRepository.findAllByOrderByCreatedAtDesc(pageable)
			: supportTicketRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
		return new AdminPageResponse<>(
			result.getContent().stream().map(this::toAdminResponse).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	@Transactional
	public AdminSupportTicketResponse adminUpdate(Authentication authentication, UUID id, UpdateSupportTicketRequest request) {
		UserPrincipal actor = principal(authentication);
		SupportTicket ticket = supportTicketRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUPPORT_TICKET_NOT_FOUND", "Support ticket not found"));
		ticket.setStatus(request.status());
		ticket.setAdminNote(request.adminNote() == null || request.adminNote().isBlank() ? null : request.adminNote().trim());
		if (request.status() == SupportTicketStatus.RESOLVED || request.status() == SupportTicketStatus.CLOSED) {
			ticket.setResolvedAt(Instant.now());
		} else {
			ticket.setResolvedAt(null);
		}
		SupportTicket saved = supportTicketRepository.save(ticket);
		auditService.log(
			actor.id(),
			actor.email(),
			"SUPPORT_TICKET_UPDATED",
			"SUPPORT_TICKET",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Support ticket updated by admin",
			Map.of("status", saved.getStatus().name())
		);
		return toAdminResponse(saved);
	}

	private int clamp(int size) {
		if (size < 1) {
			return 20;
		}
		return Math.min(size, 100);
	}

	private AppUser resolveUser(Authentication authentication) {
		UserPrincipal principal = principal(authentication);
		AppUser user = appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		if (user.getDeletedAt() != null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return user;
	}

	private UserPrincipal principal(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal;
	}

	private SupportTicketResponse toUserResponse(SupportTicket item) {
		return new SupportTicketResponse(
			item.getId(),
			item.getSubject(),
			item.getCategory(),
			item.getMessage(),
			item.getPriority(),
			item.getStatus(),
			item.getAdminNote(),
			item.getResolvedAt(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}

	private AdminSupportTicketResponse toAdminResponse(SupportTicket item) {
		return new AdminSupportTicketResponse(
			item.getId(),
			item.getUser().getId(),
			item.getUser().getEmail(),
			item.getUser().getFullName(),
			item.getSubject(),
			item.getCategory(),
			item.getMessage(),
			item.getPriority(),
			item.getStatus(),
			item.getAdminNote(),
			item.getResolvedAt(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}
}
