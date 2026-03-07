package com.beniamin.finvista.user;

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
@Table(name = "app_user")
public class AppUser {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true, length = 255)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(name = "default_currency", nullable = false, length = 3)
	private String defaultCurrency = "BDT";

	@Column(nullable = false, length = 2)
	private String language = "en";

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private UserPlan plan = UserPlan.FREE;

	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 20)
	private UserRole role = UserRole.USER;

	@Column(name = "onboarding_completed", nullable = false)
	private boolean onboardingCompleted;

	@Column(name = "onboarding_completed_at")
	private Instant onboardingCompletedAt;

	@Column(name = "referral_code", length = 32, unique = true)
	private String referralCode;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "referred_by_user_id")
	private AppUser referredByUser;

	@Column(name = "referral_reward_credits", nullable = false)
	private int referralRewardCredits;

	@Column(name = "referral_reward_granted", nullable = false)
	private boolean referralRewardGranted;

	@Column(name = "suspended", nullable = false)
	private boolean suspended;

	@Column(name = "suspended_reason", length = 255)
	private String suspendedReason;

	@Column(name = "suspended_at")
	private Instant suspendedAt;

	@Column(name = "timezone", nullable = false, length = 60)
	private String timezone = "Asia/Dhaka";

	@Column(name = "weekly_summary_email_enabled", nullable = false)
	private boolean weeklySummaryEmailEnabled = true;

	@Column(name = "nudge_opt_in", nullable = false)
	private boolean nudgeOptIn = true;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "deleted_at")
	private Instant deletedAt;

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
