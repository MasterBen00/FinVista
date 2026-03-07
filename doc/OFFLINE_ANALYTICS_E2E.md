# Offline Sync, Product Analytics, and E2E

## Offline Queue (Frontend)

FinVista now uses a stronger offline mutation queue for `POST/PUT/PATCH/DELETE` API calls.

- Dedupes identical queued actions to reduce duplicate writes.
- Retries with exponential backoff.
- Moves hard failures (including `409` conflicts) to a failed queue after retry limit.
- Exposes failed queue controls in Notifications page:
  - retry single failed action
  - clear failed queue

Primary files:

- `finvista-frontend/app/composables/useOfflineSync.ts`
- `finvista-frontend/app/composables/useApi.ts`
- `finvista-frontend/app/pages/notifications.vue`

## Product Analytics (Backend + Frontend)

FinVista now records product usage events for funnel and growth analysis.

Backend:

- DB table: `product_analytics_event`
- Ingest endpoint: `POST /api/system/analytics/events`
- Admin overview endpoint: `GET /api/admin/analytics/overview`

Frontend:

- `useAnalytics()` composable to track events safely (non-blocking)
- automatic `page_view` + `app_opened` plugin tracking
- key action tracking added for:
  - signup
  - onboarding completion/sample mode
  - transaction create/update/delete
  - report view/export
  - upgrade intent from pricing/dashboard/household
  - support ticket creation

Primary files:

- `finvista-backend/src/main/java/com/beniamin/finvista/analytics/*`
- `finvista-backend/src/main/resources/db/migration/V20__create_product_analytics_event_table.sql`
- `finvista-frontend/app/composables/useAnalytics.ts`
- `finvista-frontend/app/plugins/analytics.client.ts`

## E2E Tests (Playwright)

Playwright smoke suite added for critical user paths.

Scripts:

- `npm run test:e2e`
- `npm run test:e2e:headed`

Config + tests:

- `finvista-frontend/playwright.config.ts`
- `finvista-frontend/e2e/helpers/auth.ts`
- `finvista-frontend/e2e/smoke-navigation.spec.ts`
- `finvista-frontend/e2e/transactions.spec.ts`
- `finvista-frontend/e2e/support.spec.ts`

Environment options:

- `E2E_BASE_URL` (default: `http://localhost:3000`)
- `E2E_EMAIL`, `E2E_PASSWORD` (optional existing user credentials)

If `E2E_EMAIL/E2E_PASSWORD` are not provided, tests auto-register a temporary user.
