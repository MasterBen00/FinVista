package com.beniamin.finvista.billing;

import com.beniamin.finvista.audit.AuditService;
import com.beniamin.finvista.audit.AuditStatus;
import com.beniamin.finvista.auth.UserMapper;
import com.beniamin.finvista.auth.dto.UserProfileResponse;
import com.beniamin.finvista.auth.security.UserPrincipal;
import com.beniamin.finvista.billing.dto.CheckoutSessionResponse;
import com.beniamin.finvista.billing.dto.CreateCheckoutSessionRequest;
import com.beniamin.finvista.billing.dto.PricingPlanResponse;
import com.beniamin.finvista.common.ApiException;
import com.beniamin.finvista.user.AppUser;
import com.beniamin.finvista.user.AppUserRepository;
import com.beniamin.finvista.user.PlanAccessService;
import com.beniamin.finvista.user.UserPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(BillingProperties.class)
public class BillingService {
	private final AppUserRepository appUserRepository;
	private final PlanAccessService planAccessService;
	private final UserMapper userMapper;
	private final BillingProperties billingProperties;
	private final BillingCheckoutSessionRepository checkoutSessionRepository;
	private final BillingWebhookEventRepository webhookEventRepository;
	private final List<BillingProviderGateway> providerGateways;
	private final AuditService auditService;

	@Transactional(readOnly = true)
	public UserProfileResponse currentPlan(Authentication authentication) {
		AppUser user = planAccessService.requireUser(authentication);
		return userMapper.toProfileResponse(user);
	}

	@Transactional(readOnly = true)
	public List<PricingPlanResponse> pricingPlans() {
		return List.of(
			new PricingPlanResponse(
				"FREE",
				BigDecimal.ZERO,
				configuredCurrency(),
				List.of(
					"Transaction tracking and categories",
					"Dashboard and monthly reports",
					"Basic notifications and CSV import"
				)
			),
			new PricingPlanResponse(
				"PRO",
				proPrice(),
				configuredCurrency(),
				List.of(
					"AI insights and advanced report exports",
					"Family sharing and household controls",
					"Higher quotas and premium analytics"
				)
			)
		);
	}

	@Transactional
	public CheckoutSessionResponse createCheckoutSession(Authentication authentication, CreateCheckoutSessionRequest request) {
		AppUser user = planAccessService.requireUser(authentication);
		if (request.plan() != UserPlan.PRO) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Only PRO checkout is supported");
		}
		if (effectivePlan(user) == UserPlan.PRO) {
			throw new ApiException(HttpStatus.CONFLICT, "ALREADY_PRO", "User is already on Pro plan");
		}
		String provider = configuredProvider();
		BillingProviderGateway gateway = resolveGateway(provider);
		BillingCheckoutSession session = new BillingCheckoutSession();
		session.setUser(user);
		session.setRequestedPlan(UserPlan.PRO);
		session.setProvider(provider);
		session.setStatus(BillingSessionStatus.PENDING);
		session.setAmount(proPrice());
		session.setCurrency(configuredCurrency());
		session = checkoutSessionRepository.save(session);

		BillingCheckoutRequest.Result gatewayResult = gateway.createCheckout(
			new BillingCheckoutRequest(
				session.getId(),
				user.getId(),
				UserPlan.PRO,
				session.getAmount(),
				session.getCurrency(),
				configuredReturnBaseUrl()
			)
		);
		session.setProviderSessionId(gatewayResult.providerSessionId());
		session.setCheckoutUrl(gatewayResult.checkoutUrl());
		session.setExpiresAt(gatewayResult.expiresAt());
		BillingCheckoutSession saved = checkoutSessionRepository.save(session);

		auditService.log(
			user.getId(),
			user.getEmail(),
			"BILLING_CHECKOUT_CREATED",
			"BILLING_SESSION",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Checkout session created",
			Map.of("provider", provider, "plan", UserPlan.PRO.name())
		);

		return toResponse(saved);
	}

	@Transactional
	public UserProfileResponse completeMockCheckout(Authentication authentication, UUID checkoutSessionId) {
		AppUser user = planAccessService.requireUser(authentication);
		BillingCheckoutSession session = checkoutSessionRepository.findByIdAndUser_Id(checkoutSessionId, user.getId())
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CHECKOUT_SESSION_NOT_FOUND", "Checkout session not found"));
		if (!"mock".equalsIgnoreCase(session.getProvider())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Simulation is only available for mock provider");
		}
		processPaymentSuccess(session);
		return userMapper.toProfileResponse(user);
	}

	@Transactional
	public void handleWebhook(String provider, String payload, Map<String, String> headers) {
		BillingProviderGateway gateway = resolveGateway(provider);
		BillingWebhookPayload webhook = gateway.parseWebhook(provider, payload, headers, normalize(billingProperties.webhookSecret()));
		if (webhookEventRepository.findByProviderAndEventId(provider.toLowerCase(), webhook.eventId()).isPresent()) {
			return;
		}

		BillingWebhookEvent event = new BillingWebhookEvent();
		event.setProvider(provider.toLowerCase());
		event.setEventId(webhook.eventId());
		event.setEventType(webhook.eventType());
		event.setPayload(payload == null ? "{}" : payload);
		event.setStatus("RECEIVED");
		event = webhookEventRepository.save(event);

		try {
			BillingCheckoutSession session = checkoutSessionRepository.findByProviderAndProviderSessionId(
				provider.toLowerCase(),
				webhook.providerSessionId()
			).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CHECKOUT_SESSION_NOT_FOUND", "Checkout session not found for webhook"));

			String eventType = webhook.eventType().toLowerCase();
			String paymentStatus = webhook.paymentStatus().toLowerCase();
			if (eventType.contains("completed") && "paid".equals(paymentStatus)) {
				processPaymentSuccess(session);
				event.setStatus("PROCESSED");
			} else if ("failed".equals(paymentStatus)) {
				session.setStatus(BillingSessionStatus.FAILED);
				checkoutSessionRepository.save(session);
				event.setStatus("PROCESSED");
			} else {
				event.setStatus("IGNORED");
			}
			event.setProcessedAt(Instant.now());
			webhookEventRepository.save(event);
		} catch (Exception ex) {
			event.setStatus("FAILED");
			event.setErrorMessage(ex.getMessage());
			event.setProcessedAt(Instant.now());
			webhookEventRepository.save(event);
			throw ex;
		}
	}

	@Transactional
	public UserProfileResponse downgrade(Authentication authentication) {
		AppUser user = planAccessService.requireUser(authentication);
		user.setPlan(UserPlan.FREE);
		AppUser saved = appUserRepository.save(user);
		auditService.log(
			saved.getId(),
			saved.getEmail(),
			"PLAN_DOWNGRADE",
			"USER",
			saved.getId().toString(),
			AuditStatus.SUCCESS,
			"Plan downgraded to FREE",
			Map.of()
		);
		return userMapper.toProfileResponse(saved);
	}

	private void processPaymentSuccess(BillingCheckoutSession session) {
		if (session.getStatus() == BillingSessionStatus.PAID) {
			return;
		}
		AppUser user = session.getUser();
		session.setStatus(BillingSessionStatus.PAID);
		session.setCompletedAt(Instant.now());
		checkoutSessionRepository.save(session);
		user.setPlan(session.getRequestedPlan());
		appUserRepository.save(user);
		auditService.log(
			user.getId(),
			user.getEmail(),
			"PLAN_UPGRADE",
			"BILLING_SESSION",
			session.getId().toString(),
			AuditStatus.SUCCESS,
			"Plan upgraded via paid checkout",
			Map.of("provider", session.getProvider(), "requestedPlan", session.getRequestedPlan().name())
		);
	}

	private CheckoutSessionResponse toResponse(BillingCheckoutSession item) {
		return new CheckoutSessionResponse(
			item.getId(),
			item.getProvider(),
			item.getRequestedPlan(),
			item.getAmount(),
			item.getCurrency(),
			item.getCheckoutUrl(),
			item.getStatus().name(),
			item.getExpiresAt()
		);
	}

	private BillingProviderGateway resolveGateway(String provider) {
		return providerGateways.stream()
			.filter(item -> item.supports(provider))
			.findFirst()
			.orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "BILLING_PROVIDER_NOT_SUPPORTED", "Unsupported billing provider"));
	}

	private String configuredProvider() {
		String value = normalize(billingProperties.provider());
		return value == null ? "mock" : value.toLowerCase();
	}

	private String configuredCurrency() {
		String value = normalize(billingProperties.currency());
		return value == null ? "USD" : value.toUpperCase();
	}

	private BigDecimal proPrice() {
		BigDecimal value = billingProperties.proMonthlyPrice();
		return value == null || value.signum() < 0 ? BigDecimal.ZERO : value;
	}

	private String configuredReturnBaseUrl() {
		String value = normalize(billingProperties.returnBaseUrl());
		return value == null ? "http://localhost:3000/profile" : value;
	}

	private UserPlan effectivePlan(AppUser user) {
		return user.getPlan() == null ? UserPlan.FREE : user.getPlan();
	}

	private String normalize(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isBlank() ? null : trimmed;
	}

	public UUID userId(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Not authenticated");
		}
		return principal.id();
	}
}
