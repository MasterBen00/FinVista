package com.beniamin.finvista.billing;

import com.beniamin.finvista.user.UserPlan;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "billing_checkout_session")
public class BillingCheckoutSession {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private com.beniamin.finvista.user.AppUser user;

	@Enumerated(EnumType.STRING)
	@Column(name = "requested_plan", nullable = false, length = 20)
	private UserPlan requestedPlan;

	@Column(nullable = false, length = 30)
	private String provider;

	@Column(name = "provider_session_id", nullable = false, length = 160)
	private String providerSessionId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private BillingSessionStatus status;

	@Column(name = "checkout_url", columnDefinition = "TEXT")
	private String checkoutUrl;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "expires_at")
	private Instant expiresAt;

	@Column(name = "completed_at")
	private Instant completedAt;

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
