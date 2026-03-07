# FinVista Documentation

This folder is the source of truth for what has been implemented so far.

## Files

- `API_ENDPOINTS.md`: backend API contract (routes, auth, request/response shapes)
- `API_DOCS_TOOLING.md`: recommended API doc stack (OpenAPI/Swagger) and why
- `SECURITY_AUTH.md`: JWT, CSRF, refresh rotation and security behavior
- `FEATURES_IMPLEMENTED.md`: feature checklist with status and notes
- `FEATURE_DETAILS.md`: plain-language detailed explanation of every implemented feature
- `USER_FEATURE_GUIDE.md`: end-user explanation of every feature and how to use it
- `FRONTEND_ROUTES.md`: Nuxt pages, guards, and main UI behavior
- `CURRENCY_SYNC.md`: exchange-rate sync setup and behavior
- `EMAIL_DELIVERY_SETUP.md`: real email provider setup (Resend/SendGrid/SMTP), failover and webhook
- `ADMIN_SETUP.md`: how to grant admin role and verify admin access
- `PHASE2_FEATURES.md`: Phase 2 module map (budgets, goals, recurring, households, import, notifications)
- `PRODUCT_EXCELLENCE.md`: onboarding/AI depth/pro reporting/mobile growth-layer implementation
- `OPERATIONS_RUNBOOK.md`: operations checks, incident playbooks, release checklist
- `MONITORING_ALERTING.md`: metrics/alerts baseline for production observability
- `HOSTINGER_PROD_DEPLOY.md`: production deployment checklist for Hostinger (env, security gates, smoke tests)
- `DB_MIGRATION_VPS_TO_MANAGED.md`: step-by-step migration runbook from self-hosted VPS Postgres to managed Postgres
- `GO_TO_MARKET_CHECKLIST.md`: pricing/legal/support readiness before launch
- `OFFLINE_ANALYTICS_E2E.md`: offline queue hardening, product analytics pipeline, and Playwright E2E setup
- `UPDATES_2026_03_07.md`: remember-me auth, notification subscription APIs, receipt links, budget recommendations, referral rewards
- `DOCUMENTATION_WORKFLOW.md`: rule for documenting every new feature/change

## Documentation Rule (Effective Now)

For every new feature or behavior change, update docs in the same change set:

1. Update `FEATURES_IMPLEMENTED.md` if scope/status changed.
2. Update `API_ENDPOINTS.md` if any endpoint/request/response changed.
3. Update `FRONTEND_ROUTES.md` if UI route behavior changed.
4. Update `USER_FEATURE_GUIDE.md` so user-level behavior stays current.
5. Add or update a focused doc file (like `CURRENCY_SYNC.md`) if needed.
