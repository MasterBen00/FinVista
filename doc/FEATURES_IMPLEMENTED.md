# FinVista Features Implemented (Current)

This file tracks what is already built in the current codebase.

## Phase 1 (MVP)

### 1. Authentication and Profile

Status: Implemented

- Register, login, logout
- Cookie-based JWT auth (access + refresh)
- CSRF protection for unsafe HTTP methods (`XSRF-TOKEN` + `X-XSRF-TOKEN`)
- CSRF bootstrap endpoint: `GET /api/auth/csrf`
- Refresh flow with server-side refresh session table
- Refresh token replay detection:
  - rotated token reuse revokes active sessions
  - returns `REFRESH_TOKEN_REUSED`
- `GET /api/auth/me`
- Profile update (`fullName`, `defaultCurrency`, `language`)
- Password reset request + confirm flow with one-time token
- Real email delivery support for password reset
- Auth endpoint rate limiting
- Remember-me login option:
  - login payload now supports `rememberMe`
  - issues longer refresh session lifetime when enabled
  - persisted server-side per refresh session (`remember_me`)

### 2. Transactions

Status: Implemented

- Full CRUD
- Filters:
  - date range (`dateFrom`, `dateTo`)
  - month/year
  - category
  - type
  - text search
- Pagination
- Dashboard quick add modal
- Transfer support with source/destination account IDs
- Transfer validation rules on backend + frontend
- Optional receipt link per transaction (`receiptUrl`) displayed in transaction history
- Receipt upload API (`/api/transactions/receipts`) with file validation and authenticated file access

### 3. Categories

Status: Implemented

- List/create/update/delete custom categories
- Seeded default categories (18 entries including Transfer)
- Color + icon support
- Default categories protected from edit/delete in UI

### 4. Dashboard

Status: Implemented

- Current balance / net
- This month income, expense, savings rate
- Recent transactions
- Pie chart (category breakdown)
- Line chart (income vs expense trend)
- Quick add transaction modal

### 5. AI Insights

Status: Implemented

- `GET /api/insights` (on-demand trigger, not auto-loaded by UI)
- Prompt output as bilingual cards (English + Bangla)
- Provider support: Groq, OpenAI, Gemini, Ollama
- Hardening:
  - status endpoint
  - provider failover chain
  - cooldown + window cap + daily cap guardrails
  - plan-aware limits (`FREE` and `PRO`)
  - last success / last error visibility
- Plan enforcement: AI insights are Pro-only

### 6. Reports

Status: Implemented

- Summary endpoint with month/year or custom date range
- CSV export
- PDF export with polished layout
- Reports page charts: income/expense trend + category pie
- Summary currency shown explicitly in UI
- Plan enforcement:
  - monthly summary available to FREE and PRO
  - custom range + exports are Pro-only

### 7. Multi-currency (MVP)

Status: Implemented

- Transaction-level currency field
- User default currency in profile (dropdown)
- Conversion service in backend
- Exchange-rate sync support (daily scheduled, DB persisted)
- Fallback behavior when live rates unavailable
- Currency sync status endpoint for observability

### 8. UI/UX baseline

Status: Implemented

- Responsive Nuxt UI pages
- Light/dark/system theme toggle
- Loading states and toast-based feedback
- Frontend validations for auth and transactions
- PWA install support (manifest + service worker registration)
- Offline state indicator in header
- Hidden debug page for operational status

### 9. Freemium/Pro Enforcement

Status: Implemented

- Backend plan gate checks for:
  - AI insights
  - advanced reports (custom range + export)
  - household/family sharing
- UI plan gates + upgrade call-to-action on locked pages
- Checkout-session based upgrade flow with webhook reconciliation
- Mock provider simulation endpoint for local dev
- Public pricing plans endpoint for FREE vs PRO comparison
- Dedicated pricing page in frontend
- Admin per-user plan override API (protected by authenticated `ADMIN` role)

### 10. Admin Business Dashboard

Status: Implemented

- Admin overview KPI endpoint
- Admin users search/list endpoint
- Admin audit logs endpoint
- Admin email deliveries endpoint
- Admin runtime config snapshot endpoint
- Frontend admin page gated by authenticated `ADMIN` role with plan override controls

## Phase 2

### 1. Budgets per category + alerts

Status: Implemented

- Budget CRUD for month/year period
- Budget usage status endpoint
- Alert check endpoint that generates in-app notifications
- Smart budget recommendations endpoint based on last 3 months expense history (`/api/budgets/recommendations`)

### 2. Recurring transactions

Status: Implemented

- Recurring rule CRUD
- Manual run endpoint for due recurring items
- Scheduled processing support via cron config
- Auto-creates real transactions from due rules

### 3. Savings goals

Status: Implemented

- Savings goal CRUD
- Contribution endpoint
- Automatic completion when target reached
- Completion notification creation

### 4. Real multi-account/wallet system

Status: Implemented

- Account/wallet CRUD
- Account type and default account support
- Transactions linked to source/target account IDs for transfers
- Account balances derived from opening balance + transaction history

### 5. CSV import

Status: Implemented

- CSV import endpoint with multipart upload
- Generic CSV import format support

### 6. Family sharing / household users

Status: Implemented

- Household create/list
- Add/remove member APIs
- Owner/member role model with strict access checks
- Shared household views for transactions, report summary, and budget status

### 7. bKash CSV templates

Status: Implemented

- Template download endpoint with typed variants
- Import parser supports `BKASH` mapping

### 8. Notifications (in-app/email)

Status: Implemented

- In-app notifications list
- In-app notification filters (`type`, `unreadOnly`)
- Mark-as-read endpoint
- Email delivery path integrated with provider abstraction (`console|smtp|resend|sendgrid`)
- Retry/backoff handling for email send attempts
- Email preferences per event type (budget/goal/recurring/system)
- Delivery tracking with webhook status updates (`SENT`, `DELIVERED`, `BOUNCED`, `FAILED`)

### 11. Security/Ops Hardening

Status: Implemented

- Optional Redis-backed auth rate limiting (fallback to in-memory)
- Audit logs for sensitive actions (billing, household membership, password reset)
- Scheduled retention cleanup for audit/webhook/email/password-reset data
- Ops retention status endpoint with backup policy summary

### 12. Notification Delivery Maturity

Status: Implemented

- Added unread notifications endpoint (`/api/notifications/unread`) for lightweight client polling
- Added push-subscription management endpoints:
  - `GET /api/notifications/push-subscriptions`
  - `POST /api/notifications/push-subscriptions`
  - `DELETE /api/notifications/push-subscriptions`
- Frontend plugin now polls unread notifications and shows browser notifications when permission is granted.

### 13. Support Module Final Polish

Status: Implemented

- Ticket thread/conversation model:
  - multiple user/admin replies per ticket
  - internal admin-only notes in thread
- User satisfaction capture:
  - per-ticket rating (`1..5`) + optional note after ticket is resolved/closed
- SLA breach monitoring:
  - scheduled monitor detects overdue open/in-progress tickets
  - alerts admins via in-app notifications
  - optional ops channel alerts (email + Slack webhook)

### 14. Ops Monitoring + Error Tracking

Status: Implemented

- Ops alert channel service:
  - optional admin email blast (`app.ops.alerts.admin-emails`)
  - optional Slack webhook (`app.ops.alerts.slack-webhook-url`)
- Frontend runtime error capture plugin:
  - reports unhandled errors and promise rejections to backend endpoint
  - backend records as audit events for admin investigation

### 15. Performance Tuning (Current Pass)

Status: Implemented (initial)

- Dashboard summary endpoint now uses short TTL in-memory cache (per user + params).
- Report summary endpoint now uses short TTL in-memory cache (per user + date range).
- Reports summary supports `transactionLimit` to reduce payload size and frontend chunk pressure.
- Reports page now lazy-loads more transactions on demand.

### 16. Admin Audit Explorer Upgrade

Status: Implemented

- Audit logs API now supports filters:
  - status
  - action contains
  - actor email
  - search text
  - from/to date range
- Audit CSV export now supports same filters.
- Admin UI now has filter controls for faster incident forensics.

## Product Excellence Layer

Status: Implemented (phase in progress)

### 1. Better onboarding

- Dedicated first-run onboarding wizard page (`/onboarding`)
- Onboarding status API + completion API
- Optional sample data mode for instant exploration
- Guided starter budget setup inside onboarding flow
- Middleware redirect ensures new users finish onboarding before full app navigation

### 2. Stronger AI value

- Actionable tasks endpoint (`/api/insights/actions`)
- Cashflow forecast endpoint (`/api/insights/forecast`)
- Anomaly detection endpoint (`/api/insights/anomalies`)
- Dashboard AI section now includes:
  - insights cards
  - action cards with deep links
  - forecast risk panel
  - anomaly list

### 18. Weekly Value, Habit, Trust, Retention, Localized Nudges

Status: Implemented

- Engagement API module added with user-facing outcomes:
  - weekly value summary (`/api/engagement/weekly-summary`)
  - habit streak/badge status (`/api/engagement/habit-status`)
  - retention risk snapshot (`/api/engagement/retention-status`)
  - trust signals for privacy/security confidence (`/api/engagement/trust-signals`)
  - Bangladesh-focused contextual nudge (`/api/engagement/bangladesh-nudge`)
- User reminder preferences are now configurable:
  - timezone
  - weekly summary nudges
  - inactivity nudges
  - via `/api/engagement/preferences`
- Scheduled engagement jobs added:
  - inactivity nudge dispatch cron
  - weekly summary-ready reminder cron

### 19. Advanced Admin User Management

Status: Implemented

- Admin user listing now includes role and suspension state.
- New admin user lifecycle controls:
  - user detail view (`/api/admin/users/{id}`)
  - suspend user with reason (auto session revocation)
  - reactivate suspended user
  - revoke all active sessions
  - update role (`USER`/`ADMIN`)
  - update plan (`FREE`/`PRO`)
- Admin actions are audit-logged for operational traceability.
- Admin UI upgraded with direct user management panel:
  - open user detail
  - role/plan update controls
  - suspension reason input
  - session revoke action
- Dedicated User 360 admin page added:
  - route: `/admin/users/:id`
  - requires access purpose before loading data
  - uses masked-email privacy view and aggregated counters
  - every open action is audited (`ADMIN_USER_360_VIEWED`)

### 3. Pro feature depth

- Report templates endpoint
- Freelancer tax/income summary endpoint
- Scheduled report email module:
  - CRUD-ish API (create/list/toggle/delete schedules)
  - background scheduler worker sends due reports

### 4. Mobile-grade UX

- Offline write queue for unsafe API calls (`POST/PUT/PATCH/DELETE`)
- Background sync attempts on reconnect and timed interval
- Notifications page now includes browser notification enable action
- Manual offline queue flush action for debug/recovery
- Offline reliability hardening:
  - action deduplication
  - retry with exponential backoff
  - failed/dead-letter queue for repeated failures or conflicts (`409`)
  - retry/clear controls for failed queue in Notifications UI

### 5. Growth loops

- Referral system:
  - referral code generation
  - referral link sharing
  - claim referral code
  - success count visibility
- Referral rewards:
  - reward credits accumulate for referrer when referred users become active (>= 3 transactions)
  - referral summary now includes `rewardCredits` and `eligiblePendingRewards`
- Registration supports referral code input (including auto-prefill from `?ref=...`)
- Profile page includes referral sharing card
- Product analytics instrumentation:
  - event ingestion endpoint: `POST /api/system/analytics/events`
  - admin analytics overview endpoint: `GET /api/admin/analytics/overview`
  - funnel visibility in admin UI (signup -> onboarding -> transaction -> report -> upgrade intent)

### 6. Privacy, Compliance, and Support Finish

Status: Implemented

- User self-service data export endpoint (`GET /api/profile/export`) and profile action button
- User self-service account deletion (`DELETE /api/profile`) with session revocation and cookie clear
- Soft-delete lifecycle on users (`app_user.deleted_at`) to preserve referential integrity
- Public legal pages added in frontend (`/privacy`, `/terms`)
- Public support page added (`/support`) and linked in app footer/navigation
- Admin audit logs CSV export endpoint (`/api/admin/audit-logs/export.csv`)
- Security headers hardened (CSP, frame deny, strict referrer policy, permissions policy header)
- Monitoring baseline added through actuator metrics/info/prometheus exposure

### 7. In-App Support Ticket Flow

Status: Implemented

- New authenticated support API for end users:
  - `POST /api/support/tickets`
  - `GET /api/support/tickets`
- New admin support inbox API:
  - `GET /api/admin/support-tickets`
  - `PUT /api/admin/support-tickets/{id}`
- Support ticket lifecycle statuses:
  - `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`
- Priority support:
  - `LOW`, `MEDIUM`, `HIGH`
- Admin can add internal reply note visible to end user.
- Audit log events added:
  - `SUPPORT_TICKET_CREATED`
  - `SUPPORT_TICKET_UPDATED`

Support workflow maturity additions:

- Ticket assignment (`assignedAdminEmail`)
- Ticket tags (`tags[]`)
- SLA due tracking (`slaDueAt`) by priority
- First response timestamp (`firstResponseAt`)
- Split notes:
  - `publicReply` (visible to user)
  - `internalNote` (admin-only)
- Automatic email update to user when status or public reply changes

### 17. E2E Test Baseline

Status: Implemented

- Playwright test harness added (`playwright.config.ts`)
- Smoke tests for:
  - authenticated navigation across core pages
  - transaction flow basic action
  - support ticket submission flow
- Test helper supports:
  - login with provided `E2E_EMAIL/E2E_PASSWORD`
  - fallback auto-register flow for isolated environments

### 20. Localization Completion (Current Pass)

Status: Implemented (broad coverage)

- Replaced remaining high-visibility hardcoded text in newly added admin and system surfaces with i18n keys.
- Added translation keys for User 360 lifecycle actions and labels in both English and Bangla locale files.
- Kept bilingual UX pattern for AI and engagement features with explicit `textEn/textBn` fields.

### 21. Ops Readiness + Governance Signals

Status: Implemented

- New admin ops readiness API:
  - `GET /api/system/ops/readiness`
  - includes env/release and alert-channel configuration presence
  - includes auth refresh success/failure counts in the last hour
- New admin privacy-governance feed:
  - `GET /api/admin/user-360-access-logs`
  - paged list of `ADMIN_USER_360_VIEWED` audit events
  - optional actor email filter for compliance review

### 22. Production Security Startup Guard

Status: Implemented

- Startup validator prevents insecure production boot:
  - blocks if JWT secret is default/weak/missing
  - blocks if secure auth cookies are disabled in production
- Security headers are policy-driven via config:
  - `app.security.csp-policy`
  - `app.security.permissions-policy`
