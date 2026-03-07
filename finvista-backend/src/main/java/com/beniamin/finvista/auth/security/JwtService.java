package com.beniamin.finvista.auth.security;

import com.beniamin.finvista.config.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
	private static final String CLAIM_TYPE = "type";
	private static final String CLAIM_UID = "uid";
	private final SecurityProperties securityProperties;
	private final SecretKey secretKey;

	public JwtService(SecurityProperties securityProperties) {
		this.securityProperties = securityProperties;
		String normalized = normalizeSecret(securityProperties.jwt().secret());
		this.secretKey = Keys.hmacShaKeyFor(normalized.getBytes(StandardCharsets.UTF_8));
	}

	public TokenPayload generateAccessToken(UUID userId, String email) {
		Instant expiresAt = Instant.now().plus(securityProperties.jwt().accessTokenMinutes(), ChronoUnit.MINUTES);
		String token = buildToken(userId, email, "access", expiresAt);
		return new TokenPayload(token, expiresAt, null);
	}

	public TokenPayload generateRefreshToken(UUID userId, String email, UUID tokenId) {
		return generateRefreshToken(userId, email, tokenId, securityProperties.jwt().refreshTokenDays());
	}

	public TokenPayload generateRefreshToken(UUID userId, String email, UUID tokenId, int refreshDays) {
		Instant expiresAt = Instant.now().plus(refreshDays, ChronoUnit.DAYS);
		String token = buildToken(userId, email, "refresh", expiresAt, tokenId);
		return new TokenPayload(token, expiresAt, tokenId);
	}

	public Claims parse(String token) {
		return Jwts.parser()
			.verifyWith(secretKey)
			.build()
			.parseSignedClaims(token)
			.getPayload();
	}

	public boolean isAccessToken(Claims claims) {
		return "access".equals(claims.get(CLAIM_TYPE, String.class));
	}

	public boolean isRefreshToken(Claims claims) {
		return "refresh".equals(claims.get(CLAIM_TYPE, String.class));
	}

	public UUID userId(Claims claims) {
		return UUID.fromString(claims.get(CLAIM_UID, String.class));
	}

	public String email(Claims claims) {
		return claims.getSubject();
	}

	public UUID tokenId(Claims claims) {
		String id = claims.getId();
		return id == null ? null : UUID.fromString(id);
	}

	private String buildToken(UUID userId, String email, String type, Instant expiresAt) {
		return buildToken(userId, email, type, expiresAt, null);
	}

	private String buildToken(UUID userId, String email, String type, Instant expiresAt, UUID tokenId) {
		return Jwts.builder()
			.issuer(securityProperties.jwt().issuer())
			.subject(email)
			.claim(CLAIM_UID, userId.toString())
			.claim(CLAIM_TYPE, type)
			.id(tokenId == null ? null : tokenId.toString())
			.issuedAt(Date.from(Instant.now()))
			.expiration(Date.from(expiresAt))
			.signWith(secretKey)
			.compact();
	}

	private String normalizeSecret(String secret) {
		if (secret == null || secret.isBlank()) {
			return "replace-with-a-64-char-secret-for-local-dev-12345678901234567890";
		}
		if (secret.length() >= 32) {
			return secret;
		}
		return secret + "0".repeat(32 - secret.length());
	}

	public record TokenPayload(String token, Instant expiresAt, UUID tokenId) {
	}
}
