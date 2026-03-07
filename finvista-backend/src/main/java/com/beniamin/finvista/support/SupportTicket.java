package com.beniamin.finvista.support;

import com.beniamin.finvista.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "support_ticket")
public class SupportTicket {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private AppUser user;

	@Column(nullable = false, length = 140)
	private String subject;

	@Column(nullable = false, length = 40)
	private String category;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String message;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SupportTicketPriority priority = SupportTicketPriority.MEDIUM;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private SupportTicketStatus status = SupportTicketStatus.OPEN;

	@Column(name = "admin_note", columnDefinition = "TEXT")
	private String adminNote;

	@Column(name = "internal_note", columnDefinition = "TEXT")
	private String internalNote;

	@Column(name = "assigned_admin_email", length = 255)
	private String assignedAdminEmail;

	@Column(name = "tags_csv", length = 400)
	private String tagsCsv;

	@Column(name = "first_response_at")
	private Instant firstResponseAt;

	@Column(name = "sla_due_at")
	private Instant slaDueAt;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	@Column(name = "satisfaction_rating")
	private Short satisfactionRating;

	@Column(name = "satisfaction_note", columnDefinition = "TEXT")
	private String satisfactionNote;

	@Column(name = "sla_breach_alerted_at")
	private Instant slaBreachAlertedAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}
}
