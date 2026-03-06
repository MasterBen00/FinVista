package com.beniamin.finvista.plan;

import com.beniamin.finvista.user.UserPlan;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "user_plan_override")
public class UserPlanOverride {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "user_id", nullable = false, unique = true)
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "plan_override", length = 20)
	private UserPlan planOverride;

	@Column(name = "ai_daily_limit_override")
	private Integer aiDailyLimitOverride;

	@Column(name = "feature_ai_insights_enabled")
	private Boolean featureAiInsightsEnabled;

	@Column(name = "feature_advanced_reports_enabled")
	private Boolean featureAdvancedReportsEnabled;

	@Column(name = "feature_family_sharing_enabled")
	private Boolean featureFamilySharingEnabled;

	@Column(name = "updated_by_email", length = 255)
	private String updatedByEmail;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		updatedAt = Instant.now();
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}
}
