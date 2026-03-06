package com.beniamin.finvista.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "audit_log")
public class AuditLog {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "actor_user_id")
	private UUID actorUserId;

	@Column(name = "actor_email", length = 255)
	private String actorEmail;

	@Column(nullable = false, length = 80)
	private String action;

	@Column(name = "target_type", length = 80)
	private String targetType;

	@Column(name = "target_id", length = 80)
	private String targetId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AuditStatus status;

	@Column(columnDefinition = "TEXT")
	private String message;

	@Column(name = "metadata_json", columnDefinition = "TEXT")
	private String metadataJson;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
