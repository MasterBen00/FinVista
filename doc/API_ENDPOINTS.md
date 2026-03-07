# FinVista API Endpoints

Base URL (local): `http://localhost:8080`

Auth model:

- JWT access token cookie: `finvista_access_token` (httpOnly)
- JWT refresh token cookie: `finvista_refresh_token` (httpOnly)
- CSRF cookie: `XSRF-TOKEN` (readable by browser JS)
- Token cookies are set by backend on login/register/refresh.
- Most endpoints require authentication via cookie-based JWT.
- For unsafe methods (`POST`, `PUT`, `PATCH`, `DELETE`), send header `X-XSRF-TOKEN` with the value from `XSRF-TOKEN` cookie.

Standard error format (`application/problem+json`):

- `title`
- `status`
- `code`
- `message`
- `detail`
- `instance`

## Public Endpoints

### Auth

- `GET /api/auth/csrf`
  - returns CSRF token metadata and sets `XSRF-TOKEN` cookie
  - use this before first unsafe request if token cookie is missing

- `POST /api/auth/register`
  - body: `{ fullName, email, password, referralCode? }`
  - validations:
    - `fullName`: 2..120 chars
    - `email`: valid email
    - `password`: 8..72, must include letters and numbers
  - returns: `AuthResponse`

- `POST /api/auth/login`
  - body: `{ email, password, rememberMe? }`
  - returns: `AuthResponse`

- `POST /api/auth/refresh`
  - body optional: `{ refreshToken }`
  - if body missing, uses refresh cookie
  - returns: `AuthResponse`
  - security behavior:
    - refresh token rotation is enforced
    - stale rotated token can return `STALE_REFRESH_TOKEN` (safe race condition handling)
    - replay/reuse abuse triggers `REFRESH_TOKEN_REUSED` and revokes active sessions for that user

- `POST /api/auth/password-reset/request`
  - body: `{ email }`
  - creates a one-time reset token and sends reset email via configured provider
  - always returns generic success message for privacy

- `POST /api/auth/password-reset/confirm`
  - body: `{ token, newPassword }`
  - validates token, updates password, invalidates active reset tokens

- `GET /actuator/health`
  - returns service health

- `GET /actuator/info`
  - public metadata endpoint

- `GET /v3/api-docs`
- `GET /v3/api-docs.yaml`
- `GET /swagger-ui.html`
- `GET /swagger-ui/**`
  - OpenAPI + Swagger UI docs endpoints
  - access behavior:
    - public if `app.security.public-api-docs=true`
    - otherwise requires authenticated `ADMIN`

- `GET /actuator/prometheus`
  - Prometheus scrape endpoint
  - access behavior:
    - public if `app.security.public-prometheus=true`
    - otherwise requires authenticated `ADMIN`

- `GET /actuator/metrics`
  - metric names and values endpoint
  - requires authentication

Auth rate limit (IP + path bucket):

- Applied on:
  - `/api/auth/login`
  - `/api/auth/register`
  - `/api/auth/refresh`
  - `/api/auth/password-reset/request`
  - `/api/auth/password-reset/confirm`
- Config:
  - `app.security.rate-limit.auth.window-seconds`
  - `app.security.rate-limit.auth.max-requests`

## Authenticated Endpoints

### Auth/Profile

- `POST /api/auth/logout`
  - revokes refresh session
  - clears auth cookies
  - returns `204`

- `GET /api/auth/me`
  - returns current `UserProfileResponse`

- `GET /api/auth/sessions`
  - returns current user device/session list (refresh-session based)
  - includes:
    - `id`, `createdAt`, `lastUsedAt`, `expiresAt`, `revokedAt`
    - `rememberMe`, `ipAddress`, `userAgent`, `current`

- `POST /api/auth/sessions/{id}/revoke`
  - revokes selected session for current user
  - returns `204`

- `PUT /api/profile`
  - body: `{ fullName, defaultCurrency, language }`
  - validations:
    - `defaultCurrency`: 3 uppercase letters (`^[A-Z]{3}$`)
    - `language`: `en` or `bn`
  - returns updated `UserProfileResponse`

- `GET /api/profile/export`
  - returns JSON export of current user data snapshot

- `DELETE /api/profile`
  - soft-deletes current user account
  - clears auth cookies and revokes active refresh sessions

### Onboarding

- `GET /api/onboarding/status`
  - returns onboarding progress:
    - `completed`
    - `hasTransactions`
    - `hasBudgets`
    - `hasCustomCategories`
    - `sampleDataAvailable`

- `POST /api/onboarding/complete`
  - body:
    - `fullName?`
    - `defaultCurrency?`
    - `language?`
    - `seedSampleData` (boolean)
    - `budgets[]`:
      - `category`
      - `type`
      - `amount`
      - `alertThresholdPercent?`
  - marks onboarding completed and optionally seeds sample data and starter budgets

- `POST /api/onboarding/sample-data`
  - quick-start endpoint to seed sample transactions and complete onboarding

### Referrals

- `GET /api/referrals/me`
  - returns:
    - `referralCode`
    - `referralLink`
    - `successfulReferrals`

- `POST /api/referrals/claim`
  - body: `{ referralCode }`
  - links current user to a referrer (one-time)

### Dashboard

- `GET /api/dashboard/summary?months=12`
  - `months` optional
  - returns `DashboardSummaryResponse`:
    - `currentBalance`, `monthIncome`, `monthExpense`, `savingsRate`
    - `recentTransactions`
    - `categoryBreakdown`
    - `monthlyTrend`

### Engagement and Retention

- `GET /api/engagement/weekly-summary?days=7`
  - returns rolling summary window:
    - `fromDate`, `toDate`
    - `summaryCurrency`
    - `income`, `expense`, `net`, `savingsRate`
    - `transactionCount`
    - `topExpenseCategory`
    - localized coaching tip (`tipEn`, `tipBn`)

- `GET /api/engagement/habit-status`
  - returns streak status:
    - `currentStreakDays`
    - `longestStreakDays`
    - `todayLogged`
    - `badgeKey`
    - localized motivation (`messageEn`, `messageBn`)

- `GET /api/engagement/retention-status`
  - returns consistency/risk snapshot:
    - `lastTransactionDate`
    - `daysSinceLastTransaction`
    - `risk` (`low|medium|high`)
    - localized message (`messageEn`, `messageBn`)

- `GET /api/engagement/trust-signals`
  - returns privacy/security confidence data:
    - `jwtCookiesHttpOnly`
    - `refreshSessionTracking`
    - `accountSoftDeleteEnabled`
    - `activeSessionCount`
    - localized trust copy

- `GET /api/engagement/bangladesh-nudge`
  - returns context-aware local finance nudge
  - localized title/text (`titleEn`, `titleBn`, `textEn`, `textBn`)

- `GET /api/engagement/preferences`
  - returns reminder preferences:
    - `timezone`
    - `weeklySummaryEmailEnabled`
    - `nudgeOptIn`

- `PUT /api/engagement/preferences`
  - body: `{ timezone, weeklySummaryEmailEnabled, nudgeOptIn }`
  - updates engagement reminder preferences

### Transactions

- `GET /api/transactions`
  - query params:
    - `type` (`INCOME|EXPENSE|TRANSFER`)
    - `category`
    - `dateFrom` (`YYYY-MM-DD`)
    - `dateTo` (`YYYY-MM-DD`)
    - `month`, `year`
    - `search`
    - `page` (default `0`)
    - `size` (default `15`)
  - returns: `TransactionPageResponse`

- `GET /api/transactions/{id}`
  - returns: `TransactionResponse`

- `POST /api/transactions`
  - body: `CreateTransactionRequest`
  - required:
    - `type`, `amount > 0`, `currency`, `category`, `transactionDate`
  - account fields:
    - `accountId` (source account/wallet)
    - `toAccountId` (destination account/wallet for transfer)
  - transfer-specific:
    - `accountId` and `toAccountId` required when `type=TRANSFER`
    - accounts must be different
  - returns: created `TransactionResponse`

- `PUT /api/transactions/{id}`
  - body: `UpdateTransactionRequest` (same constraints)
  - returns: updated `TransactionResponse`

- `DELETE /api/transactions/{id}`
  - returns `204`

- `POST /api/transactions/receipts`
  - multipart form-data:
    - `file`: `jpg|png|webp|pdf`
  - stores receipt file and returns:
    - `{ fileName, url, contentType, size }`
  - use returned `url` as `receiptUrl` in transaction create/update payload

- `GET /api/transactions/receipts/{fileName}`
  - returns stored receipt file bytes (authenticated)

### Categories

- `GET /api/categories?type=EXPENSE`
  - `type` optional
  - returns list of `CategoryResponse`

- `POST /api/categories`
  - body: `{ name, type, color, icon }`
  - validations:
    - `name` max 60
    - `color` hex (`#RRGGBB` or `RRGGBB`)
    - `icon` max 80
  - returns created `CategoryResponse`

- `PUT /api/categories/{id}`
  - body: same as create
  - returns updated `CategoryResponse`

- `DELETE /api/categories/{id}`
  - returns `204`

### Reports

- `GET /api/reports/summary`
  - query params:
    - `fromDate`, `toDate` OR `month`, `year`
    - `transactionLimit` (optional, default `100`, min `20`, max `300`)
  - returns `ReportSummaryResponse`:
    - `fromDate`, `toDate`, `summaryCurrency`
    - `totalIncome`, `totalExpense`, `netAmount`, `savingsRate`
    - `transactionCount`
    - `totalsByType`, `totalsByCategory`
    - `transactions`
  - plan behavior:
    - `month/year` summary: `FREE` and `PRO`
    - custom range (`fromDate` + `toDate`): `PRO` only

- `GET /api/reports/export/csv`
  - same filters as summary
  - returns downloadable `text/csv`
  - `PRO` only

- `GET /api/reports/export/pdf`
  - same filters as summary
  - returns downloadable PDF bytes
  - `PRO` only

- `GET /api/reports/templates`
  - returns report templates:
    - `key`, `title`, `description`, `proOnly`

- `GET /api/reports/freelancer/summary?year=2026`
  - `PRO` only
  - returns yearly freelancer income summary + estimated tax reserve

- `GET /api/reports/schedules`
  - returns scheduled email report jobs for current user

- `POST /api/reports/schedules`
  - `PRO` only
  - body:
    - `templateKey` (`monthly_overview|spending_deep_dive|freelancer_tax`)
    - `frequency` (`DAILY|WEEKLY|MONTHLY`)
    - `timezone` (IANA, e.g. `Asia/Dhaka`)
    - `emailTo`
  - creates scheduled report email job

- `PUT /api/reports/schedules/{id}/active?active=true|false`
  - toggles schedule active state

- `DELETE /api/reports/schedules/{id}`
  - deletes schedule

### AI Insights

- `GET /api/insights?days=60`
  - `days` must be between `30` and `90`
  - returns array of:
    - `{ title, textEn, textBn, emoji }`
  - `PRO` only
  - guardrails per user:
    - cooldown seconds
    - max requests per time window
    - daily quota
    - quota is plan-aware (`FREE` vs `PRO`)
  - provider strategy:
    - tries configured provider first
    - then failover providers in configured order until one succeeds

- `GET /api/insights/status`
  - returns:
    - `configuredProvider`
    - `activeProvider`
    - `failoverOrder`
    - `supported`
    - `healthy`
    - `plan`
    - `lastSuccessAt`
    - `lastError`
    - `cooldownSeconds`
    - `maxRequestsPerWindow`
    - `windowSeconds`
    - `dailyLimit`

- `GET /api/insights/actions`
  - returns actionable tasks derived from current spending behavior
  - each item:
    - `title`, `textEn`, `textBn`, `priority`, `route`

- `GET /api/insights/forecast?days=30`
  - returns cashflow projection:
    - `daysProjected`
    - `currentBalance`
    - `projectedBalance`
    - `projectedIncome`
    - `projectedExpense`
    - `riskLevel`
    - `notes[]`

- `GET /api/insights/anomalies`
  - returns possible abnormal expense transactions:
    - `transactionId`, `transactionDate`, `category`, `amount`, `severity`
    - `reasonEn`, `reasonBn`

### Currency Sync Observability

- `GET /api/system/currency-sync/status`
  - returns:
    - `enabled`
    - `providerBaseUrl`
    - `baseCurrency`
    - `lastRateDate`
    - `lastSuccessfulSyncAt`
    - `lastError`

### Billing / Plan

- `GET /api/billing/pricing`
  - public endpoint
  - returns available plans and monthly price data for UI pricing page

- `GET /api/billing/plan`
  - returns current user profile with plan (`FREE` or `PRO`)

- `GET /api/plan/policy`
  - returns effective plan-policy feature limits for current authenticated user
  - includes booleans and limits used by frontend feature gates

- `POST /api/billing/checkout-session`
  - body: `{ plan: "PRO" }`
  - creates provider checkout session and returns checkout URL/session metadata
  - used by UI upgrade flow

- `POST /api/billing/checkout-session/{id}/simulate-success`
  - local/dev helper for mock provider
  - marks checkout as paid and upgrades current user plan

- `POST /api/billing/webhook/{provider}`
  - provider webhook ingestion (`mock` now, pluggable for real provider)
  - reconciles payment status with local checkout session
  - CSRF-exempt endpoint for external callbacks

- `POST /api/billing/downgrade`
  - mock downgrade endpoint (`PRO` -> `FREE`)
  - returns updated user profile

### Accounts / Wallets

- `GET /api/accounts`
  - returns list of `AccountResponse`

- `POST /api/accounts`
  - body: `AccountRequest`
  - returns created `AccountResponse`

- `PUT /api/accounts/{id}`
  - body: `AccountRequest`
  - returns updated `AccountResponse`

- `DELETE /api/accounts/{id}`
  - returns `204`

### Budgets

- `GET /api/budgets?month=3&year=2026`
  - `month` and `year` optional
  - returns list of `BudgetResponse`

- `GET /api/budgets/status?month=3&year=2026`
  - returns list of `BudgetStatusResponse`

- `POST /api/budgets/check-alerts?month=3&year=2026`
  - checks thresholds and emits notifications where applicable
  - returns list of `BudgetStatusResponse`

- `POST /api/budgets`
  - body: `BudgetRequest`
  - returns created `BudgetResponse`

- `PUT /api/budgets/{id}`
  - body: `BudgetRequest`
  - returns updated `BudgetResponse`

- `DELETE /api/budgets/{id}`
  - returns `204`

### Savings Goals

- `GET /api/goals`
  - returns list of `SavingsGoalResponse`

- `POST /api/goals`
  - body: `SavingsGoalRequest`
  - returns created `SavingsGoalResponse`

- `PUT /api/goals/{id}`
  - body: `SavingsGoalRequest`
  - returns updated `SavingsGoalResponse`

- `POST /api/goals/{id}/contribute`
  - body: `SavingsContributionRequest`
  - returns updated `SavingsGoalResponse`

- `DELETE /api/goals/{id}`
  - returns `204`

### Recurring Transactions

- `GET /api/recurring`
  - returns list of `RecurringResponse`

- `POST /api/recurring`
  - body: `RecurringRequest`
  - returns created `RecurringResponse`

- `PUT /api/recurring/{id}`
  - body: `RecurringRequest`
  - returns updated `RecurringResponse`

- `POST /api/recurring/run-due`
  - manually runs due recurring rules for current user
  - returns list of affected `RecurringResponse`

- `DELETE /api/recurring/{id}`
  - returns `204`

### Household / Family Sharing

- `GET /api/households`
  - returns list of `HouseholdResponse`
  - `PRO` only

- `POST /api/households`
  - body: `HouseholdCreateRequest`
  - returns created `HouseholdResponse`
  - `PRO` only

- `POST /api/households/{householdId}/members`
  - body: `HouseholdAddMemberRequest` (member email)
  - returns updated `HouseholdResponse`
  - `PRO` only
  - owner-only

- `DELETE /api/households/{householdId}/members/{memberUserId}`
  - removes a member from household
  - returns `204`
  - `PRO` only
  - owner-only

- `PUT /api/households/{householdId}/members/{memberUserId}/permissions`
  - body: `{ canViewTransactions, canViewReports, canViewBudgets }`
  - updates member-level access toggles
  - `PRO` only
  - owner-only

- `GET /api/households/{householdId}/shared/transactions`
  - shared transactions for household members
  - query: `month`, `year`, `page`, `size`
  - member or owner access required + `canViewTransactions`
  - `PRO` only

- `GET /api/households/{householdId}/shared/reports/summary`
  - shared summary report for household members
  - query: `month`, `year` or custom range
  - member or owner access required + `canViewReports`
  - `PRO` only

- `GET /api/households/{householdId}/shared/budgets/status`
  - shared budget status across household members
  - query: `month`, `year`
  - member or owner access required + `canViewBudgets`
  - `PRO` only

### Notifications

- `GET /api/notifications`
  - optional query:
    - `type` (`BUDGET_ALERT|RECURRING_APPLIED|SAVINGS_GOAL|SYSTEM|EMAIL`)
    - `unreadOnly` (`true|false`)
  - returns list of `NotificationResponse`

- `POST /api/notifications/{id}/read`
  - marks notification as read
  - returns `204`

- `GET /api/notifications/preferences`
  - returns user email notification preferences

- `PUT /api/notifications/preferences`
  - body: `{ budgetAlertEmail, savingsGoalEmail, recurringEmail, systemEmail }`
  - updates user email notification preferences

- `POST /api/notifications/email/send`
  - body: `NotificationEmailStubRequest`
  - sends manual email via configured provider with delivery tracking
  - returns `204`

### Support Tickets

- `POST /api/support/tickets`
  - body:
    - `subject` (required, max 140)
    - `category` (required, max 40)
    - `message` (required, 10..5000)
    - `priority` (`LOW|MEDIUM|HIGH`)
  - creates support/feedback ticket for current user

- `GET /api/support/tickets`
  - returns current user ticket list ordered by latest first
  - includes:
    - `publicReply`
    - `assignedAdminEmail`
    - `tags[]`
    - `messages[]` (thread timeline)
    - `firstResponseAt`
    - `slaDueAt`
    - `satisfactionRating`

- `POST /api/support/tickets/{id}/messages`
  - body: `{ message }`
  - adds user reply in ticket thread

- `POST /api/support/tickets/{id}/satisfaction`
  - body: `{ rating: 1..5, note? }`
  - submits user satisfaction score after resolution

### Email Webhook

- `POST /api/email/webhook/{provider}`
  - provider email event callback (`delivered`, `bounced`, `failed`)
  - updates email delivery tracking
  - optional signature header: `X-Email-Signature`

### Admin Plan Policy

- `GET /api/admin/overview`
  - requires authenticated user with `ADMIN` role
  - returns business KPI snapshot (users, plans, households, monthly transactions, email failures)

- `GET /api/admin/users?search=&page=0&size=10`
  - requires authenticated user with `ADMIN` role
  - returns paged user list for admin management
  - includes role and suspension state per user

- `GET /api/admin/users/{id}`
  - requires authenticated user with `ADMIN` role
  - returns detailed user lifecycle profile:
    - role, plan, suspension state/reason
    - engagement preferences
    - transaction/session activity counters

- `GET /api/admin/users/{id}/overview?purpose=...`
  - requires authenticated user with `ADMIN` role
  - `purpose` is required (minimum 10 chars) for privacy/compliance traceability
  - returns privacy-safe User 360 snapshot:
    - masked email + core profile fields
    - transaction/session/support counters
    - recent user-targeted audit timeline
  - automatically writes admin audit entry: `ADMIN_USER_360_VIEWED`

- `POST /api/admin/users/{id}/suspend`
  - requires authenticated user with `ADMIN` role
  - body: `{ reason }`
  - suspends target user and revokes active sessions

- `POST /api/admin/users/{id}/reactivate`
  - requires authenticated user with `ADMIN` role
  - removes suspension and allows login again

- `POST /api/admin/users/{id}/revoke-sessions`
  - requires authenticated user with `ADMIN` role
  - revokes all active refresh sessions for target user

- `PUT /api/admin/users/{id}/role`
  - requires authenticated user with `ADMIN` role
  - body: `{ role: "USER" | "ADMIN" }`
  - updates target user role

- `PUT /api/admin/users/{id}/plan`
  - requires authenticated user with `ADMIN` role
  - body: `{ plan: "FREE" | "PRO" }`
  - updates target user base plan directly

- `GET /api/admin/audit-logs?page=0&size=10`
  - requires authenticated user with `ADMIN` role
  - returns paged audit log feed
  - optional filters:
    - `status` (`SUCCESS|FAILED`)
    - `action`
    - `actorEmail`
    - `search`
    - `fromDate`, `toDate`

- `GET /api/admin/audit-logs/export.csv`
  - requires authenticated user with `ADMIN` role
  - exports audit logs as CSV download
  - supports same filters as `GET /api/admin/audit-logs`

- `GET /api/admin/user-360-access-logs?actorEmail=&page=0&size=20`
  - requires authenticated user with `ADMIN` role
  - returns paged audit log feed for User 360 access events (`ADMIN_USER_360_VIEWED`)
  - optional filter:
    - `actorEmail`

- `GET /api/admin/email-deliveries?page=0&size=10`
  - requires authenticated user with `ADMIN` role
  - returns paged outbound email delivery records

- `GET /api/admin/runtime-config`
  - requires authenticated user with `ADMIN` role
  - returns runtime config snapshot (billing, mail, rate-limit settings)

- `GET /api/admin/support-tickets?status=OPEN&page=0&size=20`
  - requires authenticated user with `ADMIN` role
  - returns paged support inbox for operations team
  - optional filters:
    - `priority`
    - `assignedEmail`
    - `search`

- `PUT /api/admin/support-tickets/{id}`
  - requires authenticated user with `ADMIN` role
  - body: `{ status, priority?, assignedAdminEmail?, tags?, publicReply?, internalNote? }`
  - updates lifecycle, SLA context, assignment, public reply, and internal notes

- `POST /api/admin/support-tickets/{id}/messages`
  - requires authenticated user with `ADMIN` role
  - body: `{ message, internal? }`
  - adds admin reply to support thread (`internal=true` is admin-only)

- `GET /api/admin/plan-policy?email=user@example.com`
  - requires authenticated user with `ADMIN` role
  - returns effective plan policy for user (after overrides)

- `PUT /api/admin/plan-policy`
  - requires authenticated user with `ADMIN` role
  - body: `{ email, planOverride, aiInsightsEnabled, advancedReportsEnabled, familySharingEnabled, aiDailyLimit, clearOverride }`
  - upserts or clears per-user policy override

### Ops Retention

- `GET /api/system/ops/retention-status`
  - returns retention windows and configured backup policy summary

- `POST /api/system/ops/client-errors`
  - records frontend runtime error event for ops audit/debug
  - body: `{ message, stack?, url?, userAgent?, level? }`

- `POST /api/system/ops/alerts/test`
  - requires authenticated user with `ADMIN` role
  - sends test alert through configured ops channels (email/slack)

- `GET /api/system/ops/readiness`
  - requires authenticated user with `ADMIN` role
  - returns runtime readiness snapshot:
    - `environment`, `release`
    - `alertsEnabled`
    - `adminEmailsConfigured`
    - `slackWebhookConfigured`
    - `authRefreshFailuresLastHour`
    - `authRefreshSuccessLastHour`

### Product Analytics

- `POST /api/system/analytics/events`
  - records product usage events from authenticated frontend sessions
  - body:
    - `eventName` (required, max 80)
    - `pagePath` (optional)
    - `sessionId` (optional)
    - `properties` (optional object, safely truncated server-side)

- `GET /api/admin/analytics/overview?fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD`
  - requires authenticated user with `ADMIN` role
  - returns:
    - funnel stage counts (distinct users per stage)
    - conversion percentage from previous stage
    - top events list in date range

### CSV Import + Templates

- `POST /api/import/csv`
  - multipart form-data:
    - `type`: `GENERIC | BKASH` (optional, default `GENERIC`)
    - `file`: CSV file (required)
  - returns `CsvImportResponse` (`imported`, `skipped`, `errors`)

- `GET /api/import/templates/csv?type=GENERIC`
  - `type`: `GENERIC | BKASH`
  - returns downloadable template CSV

## Main Config Keys

- Security/JWT:
  - `app.security.allowed-origins`
  - `app.security.allowed-origin-patterns`
  - `app.security.csp-policy`
  - `app.security.permissions-policy`
  - `app.security.public-api-docs`
  - `app.security.jwt.access-token-minutes`
  - `app.security.jwt.refresh-token-days`
  - `app.security.jwt.secret`
  - `app.security.jwt.cookie-secure`
  - response security headers via `SecurityConfig`:
    - Content-Security-Policy
    - frame deny
    - strict referrer policy
    - permissions policy

- Billing:
  - `app.billing.provider`
  - `app.billing.webhook-secret`
  - `app.billing.return-base-url`
  - `app.billing.currency`
  - `app.billing.pro-monthly-price`

- AI:
  - `app.ai.provider` (`groq|openai|gemini|ollama`)
  - `app.ai.failover-order` (comma-separated provider chain)
  - `app.ai.*.base-url`
  - `app.ai.*.api-key`
  - `app.ai.*.model`
  - `app.ai.guardrail.cooldown-seconds`
  - `app.ai.guardrail.max-requests-per-window`
  - `app.ai.guardrail.window-seconds`
  - `app.ai.guardrail.daily-limit`
  - `app.ai.guardrail.free.*`
  - `app.ai.guardrail.pro.*`

- Mail:
  - `app.mail.provider` (`console|smtp|resend|sendgrid`)
  - `app.mail.failover-order`
  - `app.mail.webhook-secret`
  - `app.mail.from`
  - `app.mail.retries`
  - `app.mail.retry-backoff-ms`
  - `app.mail.reset-link-base`
  - `app.mail.resend.base-url`
  - `app.mail.resend.api-key`
  - `app.mail.sendgrid.base-url`
  - `app.mail.sendgrid.api-key`

- Plan Policy:
  - `app.plan.free.*`
  - `app.plan.pro.*`

- Admin:
  - `app.admin.bootstrap-emails`

- Ops:
  - `app.ops.retention-cron`
  - `app.ops.audit-log-retention-days`
  - `app.ops.webhook-retention-days`
  - `app.ops.email-delivery-retention-days`
  - `app.ops.password-reset-retention-days`
  - `app.ops.backup-policy`
  - `app.ops.environment`
  - `app.ops.release`
  - `app.ops.alerts.enabled`
  - `app.ops.alerts.admin-emails`
  - `app.ops.alerts.slack-webhook-url`

- Engagement:
  - `app.engagement.inactivity-cron`
  - `app.engagement.weekly-summary-cron`

- Monitoring:
  - `management.endpoints.web.exposure.include`
  - `management.endpoint.health.show-details`
  - `management.metrics.tags.application`

- Currency:
  - `app.currency.enabled`
  - `app.currency.base-url`
  - `app.currency.api-key`
  - `app.currency.base-currency`
  - `app.currency.sync-cron`
  - `app.currency.timeout-seconds`

- Storage:
  - `app.storage.receipts-dir`
  - `app.storage.max-receipt-file-size-bytes`
  - `app.storage.allowed-receipt-content-types`

## Recent Additions (2026-03-07)

- `POST /api/auth/login`
  - request supports optional `rememberMe: boolean`

- `GET /api/notifications/unread`
  - returns latest unread notifications for current user

- `GET /api/notifications/push-subscriptions`
  - list active browser push subscription records

- `POST /api/notifications/push-subscriptions`
  - register/update subscription
  - request:
    - `endpoint: string`
    - `p256dh: string`
    - `auth: string`

- `DELETE /api/notifications/push-subscriptions`
  - deactivate subscription by endpoint
  - request:
    - `endpoint: string`

- `GET /api/budgets/recommendations`
  - returns recommended budget amounts from recent expense history

- `GET /api/referrals/me`
  - response includes:
    - `rewardCredits: number`
    - `eligiblePendingRewards: number`

- `POST /api/referrals/claim`
  - response includes:
    - `rewardCredits: number`
    - `eligiblePendingRewards: number`

- `POST /api/transactions`, `PUT /api/transactions/{id}`, `GET /api/transactions*`
  - transaction payload/response supports optional `receiptUrl`
