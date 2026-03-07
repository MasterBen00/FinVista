# Hostinger Production Deploy Checklist

This checklist is the minimum baseline to deploy FinVista as a production app.

## 1. Prepare Domain + SSL

1. Configure your frontend domain (for example `https://app.your-domain.com`).
2. Configure your backend API domain (for example `https://api.your-domain.com`).
3. Ensure HTTPS is active on both domains before going live.

## 2. Backend Environment

Use `finvista-backend/.env.example` as template and set real values.

Required production values:

- `SPRING_PROFILES_ACTIVE=prod`
- `JWT_SECRET` (long random secret, minimum 48 chars)
- `COOKIE_SECURE=true`
- `ALLOWED_ORIGINS` with real HTTPS frontend origins only
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `BILLING_RETURN_BASE_URL` using HTTPS
- `OPS_ENVIRONMENT=production`
- `OPS_RELEASE` set to current version

If `OPS_ALERTS_ENABLED=true`, configure at least one:

- `OPS_ALERT_ADMIN_EMAILS`
- `OPS_ALERT_SLACK_WEBHOOK_URL`

## 3. Frontend Environment

Use `finvista-frontend/.env.example` as template and set:

- `NUXT_PUBLIC_API_BASE_URL=https://api.your-domain.com`

## 4. Build + Verify Locally

Backend:

```powershell
cd finvista-backend
./gradlew.bat test
./gradlew.bat bootRun --args="--spring.profiles.active=prod"
```

Frontend:

```powershell
cd finvista-frontend
npm install
npm run build
```

## 5. Deploy

Deploy backend and frontend with the same env values used in local verification.

## 6. Post-Deploy Smoke Tests

1. Login with Remember Me and reload browser.
2. Verify `/api/auth/refresh` works with cookies over HTTPS.
3. Open key pages: dashboard, transactions, reports, support, profile.
4. Check alerts channel works (trigger a test alert if available).
5. Confirm actuator health endpoint responds.

## 7. Rollback Readiness

1. Keep previous backend artifact/image available.
2. Ensure DB backup is valid and restorable.
3. Tag release with the same `OPS_RELEASE` value.
