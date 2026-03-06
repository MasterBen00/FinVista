package com.beniamin.finvista.goal;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.goal.dto.SavingsContributionRequest;
import com.beniamin.finvista.goal.dto.SavingsGoalRequest;
import com.beniamin.finvista.goal.dto.SavingsGoalResponse;
import com.beniamin.finvista.notification.NotificationService;
import com.beniamin.finvista.notification.NotificationType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SavingsGoalService {
	private final SavingsGoalRepository savingsGoalRepository;
	private final AppUserRepository appUserRepository;
	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public List<SavingsGoalResponse> list(Authentication authentication) {
		UUID userId = userId(authentication);
		return savingsGoalRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
	}

	@Transactional
	public SavingsGoalResponse create(Authentication authentication, SavingsGoalRequest request) {
		AppUser user = user(authentication);
		SavingsGoal goal = new SavingsGoal();
		goal.setUser(user);
		apply(goal, request);
		goal.setCurrentAmount(BigDecimal.ZERO);
		return toResponse(savingsGoalRepository.save(goal));
	}

	@Transactional
	public SavingsGoalResponse update(Authentication authentication, UUID id, SavingsGoalRequest request) {
		UUID userId = userId(authentication);
		SavingsGoal goal = savingsGoalRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GOAL_NOT_FOUND", "Savings goal not found"));
		apply(goal, request);
		return toResponse(savingsGoalRepository.save(goal));
	}

	@Transactional
	public SavingsGoalResponse contribute(Authentication authentication, UUID id, SavingsContributionRequest request) {
		UUID userId = userId(authentication);
		SavingsGoal goal = savingsGoalRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GOAL_NOT_FOUND", "Savings goal not found"));
		goal.setCurrentAmount(goal.getCurrentAmount().add(request.amount()));
		if (goal.getCurrentAmount().compareTo(goal.getTargetAmount()) >= 0) {
			goal.setStatus(SavingsGoalStatus.COMPLETED);
			notificationService.push(userId, NotificationType.SAVINGS_GOAL, "Goal completed", "You completed goal: " + goal.getName());
		}
		return toResponse(savingsGoalRepository.save(goal));
	}

	@Transactional
	public void delete(Authentication authentication, UUID id) {
		UUID userId = userId(authentication);
		SavingsGoal goal = savingsGoalRepository.findByIdAndUser_Id(id, userId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GOAL_NOT_FOUND", "Savings goal not found"));
		savingsGoalRepository.delete(goal);
	}

	private void apply(SavingsGoal goal, SavingsGoalRequest request) {
		goal.setName(request.name().trim());
		goal.setTargetAmount(request.targetAmount());
		goal.setCurrency(request.currency().trim().toUpperCase());
		goal.setTargetDate(request.targetDate());
		goal.setStatus(request.status());
	}

	private SavingsGoalResponse toResponse(SavingsGoal goal) {
		double progress = goal.getTargetAmount().signum() == 0
			? 0
			: goal.getCurrentAmount().multiply(BigDecimal.valueOf(100))
				.divide(goal.getTargetAmount(), 2, RoundingMode.HALF_UP)
				.doubleValue();
		return new SavingsGoalResponse(
			goal.getId(),
			goal.getName(),
			goal.getTargetAmount(),
			goal.getCurrentAmount(),
			goal.getCurrency(),
			goal.getTargetDate(),
			goal.getStatus(),
			progress,
			goal.getCreatedAt(),
			goal.getUpdatedAt()
		);
	}

	private UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}

	private AppUser user(Authentication authentication) {
		UUID userId = userId(authentication);
		return appUserRepository.findById(userId)
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}
}
