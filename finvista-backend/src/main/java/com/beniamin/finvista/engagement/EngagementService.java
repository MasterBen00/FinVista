package com.beniamin.finvista.engagement;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.auth.session.RefreshTokenSessionRepository;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.currency.CurrencyConversionService;
import com.beniamin.finvista.engagement.dto.BangladeshNudgeResponse;
import com.beniamin.finvista.engagement.dto.EngagementPreferenceRequest;
import com.beniamin.finvista.engagement.dto.EngagementPreferenceResponse;
import com.beniamin.finvista.engagement.dto.HabitStatusResponse;
import com.beniamin.finvista.engagement.dto.RetentionStatusResponse;
import com.beniamin.finvista.engagement.dto.TrustSignalsResponse;
import com.beniamin.finvista.engagement.dto.WeeklySummaryResponse;
import com.beniamin.finvista.notification.NotificationService;
import com.beniamin.finvista.notification.NotificationType;
import com.beniamin.finvista.transaction.TransactionEntry;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.transaction.TransactionType;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EngagementService {
	private final AppUserRepository appUserRepository;
	private final TransactionRepository transactionRepository;
	private final CurrencyConversionService currencyConversionService;
	private final RefreshTokenSessionRepository refreshTokenSessionRepository;
	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public WeeklySummaryResponse weeklySummary(Authentication authentication, Integer days) {
		AppUser user = currentUser(authentication);
		int windowDays = days == null ? 7 : days;
		if (windowDays < 3 || windowDays > 31) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Days must be between 3 and 31");
		}
		LocalDate toDate = LocalDate.now(resolveUserZone(user));
		LocalDate fromDate = toDate.minusDays(windowDays - 1L);

		List<TransactionEntry> items = transactionRepository
			.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(user.getId(), fromDate, toDate);
		BigDecimal income = BigDecimal.ZERO;
		BigDecimal expense = BigDecimal.ZERO;
		Map<String, BigDecimal> expenseByCategory = new HashMap<>();
		for (TransactionEntry item : items) {
			BigDecimal converted = convert(item, user.getDefaultCurrency());
			if (item.getType() == TransactionType.INCOME) {
				income = income.add(converted);
			}
			if (item.getType() == TransactionType.EXPENSE) {
				expense = expense.add(converted);
				expenseByCategory.merge(item.getCategory(), converted, BigDecimal::add);
			}
		}
		BigDecimal net = income.subtract(expense);
		BigDecimal savingsRate = income.signum() <= 0
			? BigDecimal.ZERO
			: net.multiply(BigDecimal.valueOf(100)).divide(income, 2, RoundingMode.HALF_UP);
		String topExpenseCategory = expenseByCategory.entrySet().stream()
			.max(Comparator.comparing(Map.Entry::getValue))
			.map(Map.Entry::getKey)
			.orElse("N/A");
		String tipEn = net.signum() >= 0
			? "Great progress. Keep this pace and allocate a small amount to savings first."
			: "Expenses are ahead of income. Reduce one variable cost this week and track it daily.";
		String tipBn = net.signum() >= 0
			? "দারুণ অগ্রগতি। এই গতি ধরে রেখে সেভিংস আগে আলাদা করে রাখুন।"
			: "এই সপ্তাহে খরচ আয়ের চেয়ে বেশি। একটি পরিবর্তনশীল খরচ কমিয়ে প্রতিদিন ট্র্যাক করুন।";
		return new WeeklySummaryResponse(
			fromDate,
			toDate,
			user.getDefaultCurrency(),
			income,
			expense,
			net,
			savingsRate,
			items.size(),
			topExpenseCategory,
			tipEn,
			tipBn
		);
	}

	@Transactional(readOnly = true)
	public HabitStatusResponse habitStatus(Authentication authentication) {
		AppUser user = currentUser(authentication);
		LocalDate today = LocalDate.now(resolveUserZone(user));
		List<LocalDate> dates = transactionRepository.distinctTransactionDatesInRange(user.getId(), today.minusDays(365), today);
		int longestStreak = 0;
		int running = 0;
		LocalDate previous = null;
		for (int i = dates.size() - 1; i >= 0; i--) {
			LocalDate current = dates.get(i);
			if (previous == null || current.equals(previous.plusDays(1))) {
				running++;
			} else {
				running = 1;
			}
			longestStreak = Math.max(longestStreak, running);
			previous = current;
		}
		boolean todayLogged = dates.stream().anyMatch(today::equals);
		int currentStreak = computeCurrentStreak(dates, today);
		String badgeKey = currentStreak >= 30 ? "streak_master" : currentStreak >= 14 ? "streak_builder" : "starter";
		String messageEn = currentStreak >= 7
			? "You are building a strong money habit. Keep logging daily."
			: "Log one transaction daily for 7 days to unlock your first streak badge.";
		String messageBn = currentStreak >= 7
			? "আপনি ভালো মানি হ্যাবিট তৈরি করছেন। প্রতিদিন লগ করা চালিয়ে যান।"
			: "প্রথম স্ট্রিক ব্যাজ পেতে টানা ৭ দিন একটি করে ট্রানজ্যাকশন লগ করুন।";
		return new HabitStatusResponse(currentStreak, longestStreak, todayLogged, badgeKey, messageEn, messageBn);
	}

	@Transactional(readOnly = true)
	public RetentionStatusResponse retentionStatus(Authentication authentication) {
		AppUser user = currentUser(authentication);
		LocalDate today = LocalDate.now(resolveUserZone(user));
		LocalDate lastDate = transactionRepository.lastTransactionDate(user.getId());
		int daysSince = lastDate == null ? 999 : (int) ChronoUnit.DAYS.between(lastDate, today);
		String risk = daysSince <= 2 ? "low" : daysSince <= 7 ? "medium" : "high";
		String messageEn = switch (risk) {
			case "low" -> "You are active. Keep your money timeline clean this week.";
			case "medium" -> "You are drifting a little. Add your latest expense today.";
			default -> "No recent tracking detected. Start again with one quick entry now.";
		};
		String messageBn = switch (risk) {
			case "low" -> "আপনি নিয়মিত আছেন। এই সপ্তাহেও ট্র্যাকিং চালিয়ে যান।";
			case "medium" -> "ট্র্যাকিং কিছুটা কমে গেছে। আজই সর্বশেষ খরচটি যোগ করুন।";
			default -> "সাম্প্রতিক ট্র্যাকিং নেই। এখনই একটি কুইক এন্ট্রি দিয়ে আবার শুরু করুন।";
		};
		return new RetentionStatusResponse(lastDate, daysSince, risk, messageEn, messageBn);
	}

	@Transactional(readOnly = true)
	public TrustSignalsResponse trustSignals(Authentication authentication) {
		AppUser user = currentUser(authentication);
		long activeSessions = refreshTokenSessionRepository.countByUser_IdAndRevokedAtIsNull(user.getId());
		return new TrustSignalsResponse(
			true,
			true,
			true,
			activeSessions,
			"Your sessions are tracked per device, JWT is in secure httpOnly cookies, and account delete uses soft-delete protection.",
			"আপনার প্রতিটি ডিভাইস সেশন ট্র্যাক হয়, JWT সিকিউর httpOnly কুকিতে থাকে, এবং অ্যাকাউন্ট ডিলিট সফট-ডিলিট সুরক্ষায় হয়।"
		);
	}

	@Transactional(readOnly = true)
	public BangladeshNudgeResponse bangladeshNudge(Authentication authentication) {
		AppUser user = currentUser(authentication);
		LocalDate today = LocalDate.now(resolveUserZone(user));
		if (today.getDayOfMonth() <= 5) {
			return new BangladeshNudgeResponse(
				"salary_week",
				"Salary week plan",
				"বেতন সপ্তাহ পরিকল্পনা",
				"Set aside savings first this week, then split rent, food, and transport budgets.",
				"এই সপ্তাহে আগে সেভিংস আলাদা করুন, তারপর ভাড়া, খাবার ও যাতায়াত বাজেট ভাগ করুন।"
			);
		}
		return new BangladeshNudgeResponse(
			"mid_month_check",
			"Mid-month check",
			"মাসের মাঝামাঝি চেক",
			"Review mobile wallet and transport spending now to avoid end-month pressure.",
			"মাস শেষে চাপ এড়াতে এখনই মোবাইল ওয়ালেট ও যাতায়াত খরচ রিভিউ করুন।"
		);
	}

	@Transactional(readOnly = true)
	public EngagementPreferenceResponse preferences(Authentication authentication) {
		AppUser user = currentUser(authentication);
		return toPreferenceResponse(user);
	}

	@Transactional
	public EngagementPreferenceResponse updatePreferences(Authentication authentication, EngagementPreferenceRequest request) {
		AppUser user = currentUser(authentication);
		ZoneId zoneId;
		try {
			zoneId = ZoneId.of(request.timezone().trim());
		} catch (Exception ex) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid timezone");
		}
		user.setTimezone(zoneId.getId());
		user.setWeeklySummaryEmailEnabled(request.weeklySummaryEmailEnabled());
		user.setNudgeOptIn(request.nudgeOptIn());
		AppUser saved = appUserRepository.save(user);
		notificationService.push(
			saved.getId(),
			NotificationType.SYSTEM,
			"Preferences updated",
			"Your engagement and reminder preferences were updated."
		);
		return toPreferenceResponse(saved);
	}

	@Transactional
	public void dispatchInactivityNudges() {
		LocalDate today = LocalDate.now(ZoneId.of("UTC"));
		List<AppUser> targets = appUserRepository.findByDeletedAtIsNullAndSuspendedFalseAndNudgeOptInTrue();
		for (AppUser user : targets) {
			LocalDate lastDate = transactionRepository.lastTransactionDate(user.getId());
			int daysSince = lastDate == null ? 999 : (int) ChronoUnit.DAYS.between(lastDate, today);
			if (daysSince < 3) {
				continue;
			}
			notificationService.push(
				user.getId(),
				NotificationType.SYSTEM,
				"Keep your streak alive",
				"Log one transaction today to keep your weekly money visibility strong."
			);
		}
	}

	@Transactional
	public void dispatchWeeklySummaryNudges() {
		List<AppUser> targets = appUserRepository.findByDeletedAtIsNullAndSuspendedFalseAndWeeklySummaryEmailEnabledTrue();
		for (AppUser user : targets) {
			LocalDate now = LocalDate.now(resolveUserZone(user));
			LocalDate fromDate = now.minusDays(6);
			List<TransactionEntry> weekItems = transactionRepository
				.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDescCreatedAtDesc(user.getId(), fromDate, now);
			if (weekItems.isEmpty()) {
				continue;
			}
			notificationService.push(
				user.getId(),
				NotificationType.SYSTEM,
				"Weekly summary ready",
				"Your weekly finance summary is ready in dashboard insights."
			);
		}
	}

	private EngagementPreferenceResponse toPreferenceResponse(AppUser user) {
		return new EngagementPreferenceResponse(
			user.getTimezone(),
			user.isWeeklySummaryEmailEnabled(),
			user.isNudgeOptIn()
		);
	}

	private int computeCurrentStreak(List<LocalDate> dates, LocalDate today) {
		if (dates.isEmpty()) {
			return 0;
		}
		List<LocalDate> sorted = dates.stream().sorted().toList();
		int streak = 0;
		LocalDate cursor = today;
		for (int i = sorted.size() - 1; i >= 0; i--) {
			LocalDate d = sorted.get(i);
			if (d.isEqual(cursor)) {
				streak++;
				cursor = cursor.minusDays(1);
				continue;
			}
			if (d.isBefore(cursor)) {
				break;
			}
		}
		return streak;
	}

	private ZoneId resolveUserZone(AppUser user) {
		try {
			return ZoneId.of(user.getTimezone());
		} catch (Exception ex) {
			return ZoneId.of("Asia/Dhaka");
		}
	}

	private BigDecimal convert(TransactionEntry entry, String defaultCurrency) {
		return currencyConversionService.convert(entry.getAmount(), entry.getCurrency(), defaultCurrency, entry.getTransactionDate());
	}

	private AppUser currentUser(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		AppUser user = appUserRepository.findByIdAndDeletedAtIsNull(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
		if (user.isSuspended()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Your account is suspended. Contact support.");
		}
		return user;
	}
}
