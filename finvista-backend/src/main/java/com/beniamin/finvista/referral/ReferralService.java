package com.beniamin.finvista.referral;

import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.referral.dto.ClaimReferralRequest;
import com.beniamin.finvista.referral.dto.ReferralSummaryResponse;
import com.beniamin.finvista.transaction.TransactionRepository;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReferralService {
	private final AppUserRepository appUserRepository;
	private final TransactionRepository transactionRepository;
	private final SecureRandom random = new SecureRandom();

	@Value("${app.billing.return-base-url:http://localhost:3000/profile}")
	private String returnBaseUrl;

	@Transactional
	public ReferralSummaryResponse summary(Authentication authentication) {
		AppUser user = user(authentication);
		grantEligibleRewards(user);
		String code = ensureCode(user);
		String appBase = deriveFrontendBase(returnBaseUrl);
		long referred = appUserRepository.countByReferredByUser_Id(user.getId());
		int pendingRewards = countEligiblePendingRewards(user.getId());
		return new ReferralSummaryResponse(
			code,
			appBase + "/register?ref=" + code,
			referred,
			user.getReferralRewardCredits(),
			pendingRewards
		);
	}

	@Transactional
	public ReferralSummaryResponse claim(Authentication authentication, ClaimReferralRequest request) {
		AppUser user = user(authentication);
		if (user.getReferredByUser() != null) {
			throw new ApiException(HttpStatus.CONFLICT, "REFERRAL_ALREADY_CLAIMED", "Referral is already linked for this account");
		}
		String code = request.referralCode().trim().toUpperCase(Locale.ROOT);
		AppUser referrer = appUserRepository.findByReferralCode(code)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REFERRAL_NOT_FOUND", "Referral code not found"));
		if (referrer.getId().equals(user.getId())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "REFERRAL_INVALID", "You cannot refer yourself");
		}
		user.setReferredByUser(referrer);
		user.setReferralRewardGranted(false);
		appUserRepository.save(user);
		return summary(authentication);
	}

	private void grantEligibleRewards(AppUser referrer) {
		var referredUsers = appUserRepository.findByReferredByUser_Id(referrer.getId());
		int newCredits = 0;
		for (AppUser referred : referredUsers) {
			if (referred.isReferralRewardGranted()) {
				continue;
			}
			long txCount = transactionRepository.countByUser_Id(referred.getId());
			if (txCount >= 3) {
				referred.setReferralRewardGranted(true);
				appUserRepository.save(referred);
				newCredits++;
			}
		}
		if (newCredits > 0) {
			referrer.setReferralRewardCredits(referrer.getReferralRewardCredits() + newCredits);
			appUserRepository.save(referrer);
		}
	}

	private int countEligiblePendingRewards(UUID referrerId) {
		int pending = 0;
		for (AppUser referred : appUserRepository.findByReferredByUser_Id(referrerId)) {
			if (!referred.isReferralRewardGranted() && transactionRepository.countByUser_Id(referred.getId()) >= 3) {
				pending++;
			}
		}
		return pending;
	}

	private AppUser user(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return appUserRepository.findById(principal.id())
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated"));
	}

	private String ensureCode(AppUser user) {
		if (user.getReferralCode() != null && !user.getReferralCode().isBlank()) {
			return user.getReferralCode();
		}
		String generated = generateCode();
		user.setReferralCode(generated);
		appUserRepository.save(user);
		return generated;
	}

	private String deriveFrontendBase(String returnBase) {
		if (returnBase == null || returnBase.isBlank()) {
			return "http://localhost:3000";
		}
		int idx = returnBase.indexOf('/', returnBase.indexOf("://") + 3);
		return idx > 0 ? returnBase.substring(0, idx) : returnBase;
	}

	private String generateCode() {
		String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
		for (int attempt = 0; attempt < 12; attempt++) {
			StringBuilder sb = new StringBuilder(8);
			for (int i = 0; i < 8; i++) {
				sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
			}
			String candidate = sb.toString();
			if (!appUserRepository.existsByReferralCode(candidate)) {
				return candidate;
			}
		}
		return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
	}
}
