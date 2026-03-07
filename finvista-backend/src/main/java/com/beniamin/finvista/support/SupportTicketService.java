package com.beniamin.finvista.support;

import com.beniamin.finvista.admin.dto.AdminPageResponse;
import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.email.EmailService;
import com.beniamin.finvista.email.dto.EmailSendRequest;
import com.beniamin.finvista.support.dto.AddSupportTicketMessageRequest;
import com.beniamin.finvista.support.dto.AdminSupportTicketResponse;
import com.beniamin.finvista.support.dto.CreateSupportTicketRequest;
import com.beniamin.finvista.support.dto.SupportTicketMessageResponse;
import com.beniamin.finvista.support.dto.SupportTicketResponse;
import com.beniamin.finvista.support.dto.SupportTicketSatisfactionRequest;
import com.beniamin.finvista.support.dto.UpdateSupportTicketRequest;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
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
	private final SupportTicketMessageRepository supportTicketMessageRepository;
	private final AppUserRepository appUserRepository;
	private final AuditService auditService;
	private final EmailService emailService;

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
		ticket.setSlaDueAt(resolveSlaDueAt(request.priority()));
		SupportTicket saved = supportTicketRepository.save(ticket);
		addMessage(saved, user, SupportTicketMessageAuthorRole.USER, request.message().trim(), false);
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
		return toUserResponse(saved, loadMessagesFor(saved, false));
	}

	@Transactional(readOnly = true)
	public List<SupportTicketResponse> mine(Authentication authentication) {
		AppUser user = resolveUser(authentication);
		return supportTicketRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
			.map(item -> toUserResponse(item, loadMessagesFor(item, false)))
			.toList();
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<SupportTicketResponse> minePage(
		Authentication authentication,
		SupportTicketStatus status,
		String search,
		int page,
		int size
	) {
		AppUser user = resolveUser(authentication);
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		String searchNormalized = normalizeLower(search);
		Page<SupportTicket> result = searchNormalized == null
			? supportTicketRepository.searchMineNoSearch(user.getId(), status, pageable)
			: supportTicketRepository.searchMineWithSearch(
				user.getId(),
				status,
				toLikePattern(searchNormalized),
				pageable
			);
		return new AdminPageResponse<>(
			result.getContent().stream().map(item -> toUserResponse(item, loadMessagesFor(item, false))).toList(),
			result.getTotalElements(),
			result.getTotalPages(),
			result.getNumber(),
			result.getSize()
		);
	}

	@Transactional(readOnly = true)
	public AdminPageResponse<AdminSupportTicketResponse> adminList(
		SupportTicketStatus status,
		SupportTicketPriority priority,
		String assignedEmail,
		String search,
		int page,
		int size
	) {
		Pageable pageable = PageRequest.of(Math.max(0, page), clamp(size), Sort.by(Sort.Direction.DESC, "createdAt"));
		String assignedEmailNormalized = normalizeLower(assignedEmail);
		String searchNormalized = normalizeLower(search);
		Page<SupportTicket> result = searchNormalized == null
			? supportTicketRepository.searchAdminNoSearch(
				status,
				priority,
				assignedEmailNormalized,
				pageable
			)
			: supportTicketRepository.searchAdminWithSearch(
				status,
				priority,
				assignedEmailNormalized,
				toLikePattern(searchNormalized),
				pageable
			);
		return new AdminPageResponse<>(
			result.getContent().stream().map(item -> toAdminResponse(item, loadMessagesFor(item, true))).toList(),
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
		SupportTicketStatus previousStatus = ticket.getStatus();
		String previousPublicReply = ticket.getAdminNote();
		ticket.setStatus(request.status());
		if (request.priority() != null) {
			ticket.setPriority(request.priority());
			ticket.setSlaDueAt(resolveSlaDueAt(request.priority()));
		}
		ticket.setAssignedAdminEmail(normalize(request.assignedAdminEmail()));
		ticket.setTagsCsv(toCsv(request.tags()));
		ticket.setAdminNote(normalize(request.publicReply()));
		ticket.setInternalNote(normalize(request.internalNote()));
		if (request.status() == SupportTicketStatus.RESOLVED || request.status() == SupportTicketStatus.CLOSED) {
			ticket.setResolvedAt(Instant.now());
		} else {
			ticket.setResolvedAt(null);
		}
		String publicReply = normalize(request.publicReply());
		if (publicReply != null) {
			addMessage(ticket, null, SupportTicketMessageAuthorRole.ADMIN, publicReply, false);
			if (ticket.getFirstResponseAt() == null) {
				ticket.setFirstResponseAt(Instant.now());
			}
		}
		String internalReply = normalize(request.internalNote());
		if (internalReply != null) {
			addMessage(ticket, null, SupportTicketMessageAuthorRole.ADMIN, internalReply, true);
		}
		SupportTicket saved = supportTicketRepository.save(ticket);
		boolean shouldNotifyUser = previousStatus != saved.getStatus()
			|| !safeEquals(previousPublicReply, saved.getAdminNote());
		if (shouldNotifyUser) {
			sendSupportUpdateEmail(saved);
		}
		auditService.log(
			actor.id(),
			actor.email(),
			"SUPPORT_TICKET_UPDATED",
			"SUPPORT_TICKET",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Support ticket updated by admin",
			Map.of(
				"status", saved.getStatus().name(),
				"priority", saved.getPriority().name(),
				"assignedAdminEmail", saved.getAssignedAdminEmail() == null ? "" : saved.getAssignedAdminEmail()
			)
		);
		return toAdminResponse(saved, loadMessagesFor(saved, true));
	}

	@Transactional
	public SupportTicketResponse addUserMessage(Authentication authentication, UUID ticketId, AddSupportTicketMessageRequest request) {
		AppUser user = resolveUser(authentication);
		SupportTicket ticket = supportTicketRepository.findById(ticketId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUPPORT_TICKET_NOT_FOUND", "Support ticket not found"));
		if (!ticket.getUser().getId().equals(user.getId())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot reply to this ticket");
		}
		addMessage(ticket, user, SupportTicketMessageAuthorRole.USER, request.message().trim(), false);
		if (ticket.getStatus() == SupportTicketStatus.RESOLVED || ticket.getStatus() == SupportTicketStatus.CLOSED) {
			ticket.setStatus(SupportTicketStatus.OPEN);
			ticket.setResolvedAt(null);
			ticket.setSlaDueAt(resolveSlaDueAt(ticket.getPriority()));
		}
		SupportTicket saved = supportTicketRepository.save(ticket);
		return toUserResponse(saved, loadMessagesFor(saved, false));
	}

	@Transactional
	public AdminSupportTicketResponse addAdminMessage(Authentication authentication, UUID ticketId, AddSupportTicketMessageRequest request) {
		principal(authentication);
		SupportTicket ticket = supportTicketRepository.findById(ticketId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUPPORT_TICKET_NOT_FOUND", "Support ticket not found"));
		boolean internal = request.internal() != null && request.internal();
		addMessage(ticket, null, SupportTicketMessageAuthorRole.ADMIN, request.message().trim(), internal);
		if (!internal && ticket.getFirstResponseAt() == null) {
			ticket.setFirstResponseAt(Instant.now());
		}
		if (!internal && ticket.getStatus() == SupportTicketStatus.OPEN) {
			ticket.setStatus(SupportTicketStatus.IN_PROGRESS);
		}
		SupportTicket saved = supportTicketRepository.save(ticket);
		if (!internal) {
			sendSupportUpdateEmail(saved);
		}
		return toAdminResponse(saved, loadMessagesFor(saved, true));
	}

	@Transactional
	public SupportTicketResponse submitSatisfaction(Authentication authentication, UUID ticketId, SupportTicketSatisfactionRequest request) {
		AppUser user = resolveUser(authentication);
		SupportTicket ticket = supportTicketRepository.findById(ticketId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUPPORT_TICKET_NOT_FOUND", "Support ticket not found"));
		if (!ticket.getUser().getId().equals(user.getId())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot rate this ticket");
		}
		if (ticket.getStatus() != SupportTicketStatus.RESOLVED && ticket.getStatus() != SupportTicketStatus.CLOSED) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Ticket must be resolved or closed before rating");
		}
		ticket.setSatisfactionRating(request.rating() == null ? null : request.rating().shortValue());
		ticket.setSatisfactionNote(normalize(request.note()));
		SupportTicket saved = supportTicketRepository.save(ticket);
		return toUserResponse(saved, loadMessagesFor(saved, false));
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

	private SupportTicketResponse toUserResponse(SupportTicket item, List<SupportTicketMessageResponse> messages) {
		return new SupportTicketResponse(
			item.getId(),
			item.getSubject(),
			item.getCategory(),
			item.getMessage(),
			item.getPriority(),
			item.getStatus(),
			item.getAdminNote(),
			item.getAssignedAdminEmail(),
			fromCsv(item.getTagsCsv()),
			messages,
			item.getResolvedAt(),
			item.getFirstResponseAt(),
			item.getSlaDueAt(),
			toInteger(item.getSatisfactionRating()),
			item.getSatisfactionNote(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}

	private AdminSupportTicketResponse toAdminResponse(SupportTicket item, List<SupportTicketMessageResponse> messages) {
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
			item.getInternalNote(),
			item.getAssignedAdminEmail(),
			fromCsv(item.getTagsCsv()),
			messages,
			item.getResolvedAt(),
			item.getFirstResponseAt(),
			item.getSlaDueAt(),
			toInteger(item.getSatisfactionRating()),
			item.getSatisfactionNote(),
			item.getCreatedAt(),
			item.getUpdatedAt()
		);
	}

	private void sendSupportUpdateEmail(SupportTicket ticket) {
		String subject = "FinVista support ticket update: " + ticket.getSubject();
		StringBuilder body = new StringBuilder();
		body.append("Hi ").append(ticket.getUser().getFullName()).append(",\n\n")
			.append("Your support ticket has an update.\n")
			.append("Status: ").append(ticket.getStatus().name()).append("\n")
			.append("Priority: ").append(ticket.getPriority().name()).append("\n");
		if (ticket.getAdminNote() != null) {
			body.append("\nSupport reply:\n").append(ticket.getAdminNote()).append("\n");
		}
		body.append("\nTicket ID: ").append(ticket.getId()).append("\n")
			.append("Open Support page in FinVista to track further updates.\n");
		emailService.send(new EmailSendRequest(
			ticket.getUser().getId(),
			ticket.getUser().getEmail(),
			subject,
			body.toString(),
			null,
			"support_update",
			ticket.getUser().getLanguage()
		));
	}

	private String normalize(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	private String normalizeLower(String value) {
		String normalized = normalize(value);
		return normalized == null ? null : normalized.toLowerCase(java.util.Locale.ROOT);
	}

	private String toLikePattern(String value) {
		return "%" + value + "%";
	}

	private String toCsv(List<String> values) {
		if (values == null || values.isEmpty()) {
			return null;
		}
		return values.stream()
			.map(this::normalize)
			.filter(item -> item != null)
			.map(item -> item.toUpperCase().replace(",", ""))
			.distinct()
			.limit(12)
			.reduce((a, b) -> a + "," + b)
			.orElse(null);
	}

	private List<String> fromCsv(String csv) {
		String normalized = normalize(csv);
		if (normalized == null) {
			return List.of();
		}
		return Arrays.stream(normalized.split(","))
			.map(String::trim)
			.filter(item -> !item.isBlank())
			.toList();
	}

	private boolean safeEquals(String a, String b) {
		return normalize(a) == null ? normalize(b) == null : normalize(a).equals(normalize(b));
	}

	private Instant resolveSlaDueAt(SupportTicketPriority priority) {
		SupportTicketPriority effective = priority == null ? SupportTicketPriority.MEDIUM : priority;
		long hours = switch (effective) {
			case HIGH -> 12L;
			case MEDIUM -> 24L;
			case LOW -> 72L;
		};
		return Instant.now().plus(hours, ChronoUnit.HOURS);
	}

	private List<SupportTicketMessageResponse> loadMessagesFor(SupportTicket ticket, boolean includeInternal) {
		List<SupportTicketMessage> messages = supportTicketMessageRepository.findByTicket_IdOrderByCreatedAtAsc(ticket.getId());
		if (messages.isEmpty()) {
			return Collections.emptyList();
		}
		return messages.stream()
			.filter(item -> includeInternal || !item.isInternal())
			.map(this::toMessageResponse)
			.toList();
	}

	private SupportTicketMessageResponse toMessageResponse(SupportTicketMessage item) {
		String authorName = item.getAuthorUser() == null ? item.getAuthorRole().name() : item.getAuthorUser().getFullName();
		return new SupportTicketMessageResponse(
			item.getId(),
			item.getAuthorRole(),
			authorName,
			item.isInternal(),
			item.getMessage(),
			item.getCreatedAt()
		);
	}

	private void addMessage(
		SupportTicket ticket,
		AppUser authorUser,
		SupportTicketMessageAuthorRole authorRole,
		String message,
		boolean internal
	) {
		SupportTicketMessage item = new SupportTicketMessage();
		item.setTicket(ticket);
		item.setAuthorUser(authorUser);
		item.setAuthorRole(authorRole);
		item.setInternal(internal);
		item.setMessage(message);
		supportTicketMessageRepository.save(item);
	}

	private Integer toInteger(Short value) {
		return value == null ? null : value.intValue();
	}
}
