# Operations Runbook

## Daily Checks

1. Verify backend health: `GET /actuator/health`
2. Check admin KPIs: `GET /api/admin/overview`
3. Review failed emails: `GET /api/admin/email-deliveries`
4. Verify currency sync: `GET /api/system/currency-sync/status`
5. Verify retention policy status: `GET /api/system/ops/retention-status`

## Incident Playbook

### Auth/Login Failures

1. Check CORS origins in `app.security.allowed-origins`
2. Check JWT secret and cookie secure flag
3. Validate CSRF endpoint `/api/auth/csrf` is reachable

### Email Delivery Failures

1. Confirm provider API key and sender identity
2. Check provider webhook status updates
3. Temporarily switch to fallback provider via `MAIL_PROVIDER`

### AI Insight Failures

1. Check `/api/insights/status`
2. Validate provider key/model config
3. Confirm plan and quota guardrails

## Backups and Retention

Recommended policy:

- Daily full backup + hourly WAL/archive snapshots
- Restore drill at least monthly
- Keep encrypted backups with 30-day minimum retention

App-level retention jobs clean:

- audit logs
- webhook events
- email delivery records
- password reset records

## Release Checklist

1. Run backend tests (`./gradlew.bat test`)
2. Run frontend build (`npm run build`)
3. Validate migrations in staging
4. Smoke test auth, transaction CRUD, reports export, notifications
5. Confirm admin role access and plan gates

