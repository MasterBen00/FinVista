# FinVista Security and Auth Notes

## JWT Cookie Model

- Access token cookie: `finvista_access_token` (short-lived, httpOnly).
- Refresh token cookie: `finvista_refresh_token` (longer-lived, httpOnly).
- Backend is stateless for access auth; refresh sessions are persisted in DB (`refresh_token_session`).

## CSRF Protection

- CSRF is enabled in Spring Security.
- CSRF cookie: `XSRF-TOKEN`.
- Required header for unsafe methods: `X-XSRF-TOKEN`.
- Bootstrap endpoint:
  - `GET /api/auth/csrf`
  - used by frontend before first unsafe request when token cookie is not present.

## Refresh Rotation and Replay Detection

- Every successful refresh creates a new refresh session token and revokes the previous session.
- If an already-revoked refresh token is reused:
  - backend returns `401` with code `REFRESH_TOKEN_REUSED`
  - active refresh sessions for that user are revoked.

## Insight Cost Controls

- Guardrails are enforced per authenticated user.
- Quotas are plan-aware:
  - `FREE`
  - `PRO`
- Enforced limits:
  - cooldown between requests
  - max requests per rolling window
  - daily quota limit
- AI provider failover reduces outage risk:
  - backend tries configured provider first
  - then attempts configured failover chain

## CORS

- Allowed origins are controlled by `app.security.allowed-origins`.
- Credentials are enabled for cookie auth.
- CSRF header `X-XSRF-TOKEN` is allowed.

## Production Notes

- Set `app.security.jwt.cookie-secure=true` behind HTTPS.
- Keep JWT secret strong and environment-managed.
- Do not expose tokens in logs.

## Header Hardening

- Backend now sets:
  - Content-Security-Policy (restrictive default policy)
  - X-Frame-Options deny
  - Referrer-Policy no-referrer
  - Permissions-Policy (`geolocation`, `microphone`, `camera`, `payment` disabled)

## Privacy Rights

- `GET /api/profile/export` provides a user data export snapshot.
- `DELETE /api/profile` performs account self-delete:
  - user is soft-deleted
  - refresh sessions are revoked
  - auth cookies are cleared
