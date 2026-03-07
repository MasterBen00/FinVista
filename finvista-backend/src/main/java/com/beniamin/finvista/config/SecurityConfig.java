package com.beniamin.finvista.config;

import com.beniamin.finvista.auth.security.AuthRateLimitFilter;
import com.beniamin.finvista.auth.security.JwtAuthenticationFilter;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.config.Customizer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {
	@Bean
	SecurityFilterChain securityFilterChain(
		HttpSecurity http,
		JwtAuthenticationFilter jwtAuthenticationFilter,
		AuthRateLimitFilter authRateLimitFilter,
		CookieCsrfTokenRepository csrfTokenRepository,
		SecurityProperties securityProperties
	) throws Exception {
		String configuredCsp = securityProperties.cspPolicy();
		final String cspPolicy = (configuredCsp == null || configuredCsp.isBlank())
			? "default-src 'self'; " +
				"script-src 'self'; " +
				"style-src 'self' 'unsafe-inline'; " +
				"img-src 'self' data: https:; " +
				"font-src 'self' data:; " +
				"connect-src 'self' https:; " +
				"frame-ancestors 'none'; " +
				"base-uri 'self'; " +
				"form-action 'self'"
			: configuredCsp;
		String configuredPermissionsPolicy = securityProperties.permissionsPolicy();
		final String permissionsPolicy = (configuredPermissionsPolicy == null || configuredPermissionsPolicy.isBlank())
			? "geolocation=(), microphone=(), camera=(), payment=()"
			: configuredPermissionsPolicy;
		http
			.cors(Customizer.withDefaults())
			.csrf(csrf -> csrf
				.csrfTokenRepository(csrfTokenRepository)
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
				.ignoringRequestMatchers("/api/billing/webhook/**", "/api/email/webhook/**")
			)
			.headers(headers -> headers
				.contentSecurityPolicy(cspConfig -> cspConfig.policyDirectives(cspPolicy))
				.frameOptions(frame -> frame.deny())
				.referrerPolicy(policy -> policy.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
				.addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", permissionsPolicy))
			)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(
					HttpMethod.POST,
					"/api/auth/login",
					"/api/auth/register",
					"/api/auth/refresh",
					"/api/auth/password-reset/request",
					"/api/auth/password-reset/confirm",
					"/api/billing/webhook/*",
					"/api/email/webhook/*"
				).permitAll()
				.requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
				.requestMatchers(HttpMethod.GET, "/api/billing/pricing").permitAll()
				.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
				.requestMatchers(HttpMethod.GET, "/actuator/info").permitAll()
				.requestMatchers(HttpMethod.GET, "/v3/api-docs", "/v3/api-docs.yaml", "/swagger-ui.html")
					.access((authentication, context) -> new org.springframework.security.authorization.AuthorizationDecision(
						securityProperties.publicApiDocs()
							|| (authentication.get() != null
								&& authentication.get().isAuthenticated()
								&& authentication.get().getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
					))
				.requestMatchers(HttpMethod.GET, "/v3/api-docs/**", "/swagger-ui/**")
					.access((authentication, context) -> new org.springframework.security.authorization.AuthorizationDecision(
						securityProperties.publicApiDocs()
							|| (authentication.get() != null
								&& authentication.get().isAuthenticated()
								&& authentication.get().getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
					))
				.requestMatchers(HttpMethod.GET, "/actuator/prometheus")
					.access((authentication, context) -> new org.springframework.security.authorization.AuthorizationDecision(
						securityProperties.publicPrometheus()
							|| (authentication.get() != null
								&& authentication.get().isAuthenticated()
								&& authentication.get().getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
					))
				.requestMatchers("/api/admin/**").hasRole("ADMIN")
				.anyRequest().authenticated()
			)
			.addFilterBefore(authRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
			.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(SecurityProperties securityProperties) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(parseCsv(securityProperties.allowedOrigins(), "http://localhost:3000"));
		configuration.setAllowedOriginPatterns(parseCsv(securityProperties.allowedOriginPatterns()));
		configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With", "X-XSRF-TOKEN"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	private List<String> parseCsv(String raw) {
		return parseCsv(raw, null);
	}

	private List<String> parseCsv(String raw, String fallback) {
		String value = (raw == null || raw.isBlank()) ? fallback : raw;
		if (value == null || value.isBlank()) {
			return List.of();
		}
		Set<String> deduped = Arrays.stream(value.split(","))
			.map(String::trim)
			.filter(item -> !item.isBlank())
			.filter(item -> !"*".equals(item))
			.map(item -> item.endsWith("/") ? item.substring(0, item.length() - 1) : item)
			.collect(Collectors.toCollection(LinkedHashSet::new));
		return List.copyOf(deduped);
	}

	@Bean
	CookieCsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookiePath("/");
		repository.setCookieName("XSRF-TOKEN");
		repository.setHeaderName("X-XSRF-TOKEN");
		return repository;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
		return config.getAuthenticationManager();
	}
}
