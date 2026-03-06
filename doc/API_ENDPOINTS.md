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
  - body: `{ fullName, email, password }`
  - validations:
    - `fullName`: 2..120 chars
    - `email`: valid email
    - `password`: 8..72, must include letters and numbers
  - returns: `AuthResponse`

- `POST /api/auth/login`
  - body: `{ email, password }`
  - returns: `AuthResponse`

- `POST /api/auth/refresh`
  - body optional: `{ refreshToken }`
  - if body missing, uses refresh cookie
  - returns: `AuthResponse`
  - security behavior:
    - refresh token rotation is enforced
    - reuse of an already-rotated refresh token triggers `REFRESH_TOKEN_REUSED` and revokes active sessions for that user

- `POST /api/auth/password-reset/request`
  - body: `{ email }`
  - creates a one-time reset token and sends reset email via configured provider
  - always returns generic success message for privacy

- `POST /api/auth/password-reset/confirm`
  - body: `{ token, newPassword }`
  - validates token, updates password, invalidates active reset tokens

- `GET /actuator/health`
  - returns service health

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

- `PUT /api/profile`
  - body: `{ fullName, defaultCurrency, language }`
  - validations:
    - `defaultCurrency`: 3 uppercase letters (`^[A-Z]{3}$`)
    - `language`: `en` or `bn`
  - returns updated `UserProfileResponse`

### Dashboard

- `GET /api/dashboard/summary?months=12`
  - `months` optional
  - returns `DashboardSummaryResponse`:
    - `currentBalance`, `monthIncome`, `monthExpense`, `savingsRate`
    - `recentTransactions`
    - `categoryBreakdown`
    - `monthlyTrend`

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

- `GET /api/billing/plan`
  - returns current user profile with plan (`FREE` or `PRO`)

- `POST /api/billing/upgrade`
  - mock upgrade endpoint for current user (`FREE` -> `PRO`)
  - can be disabled by config
  - returns updated user profile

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

- `GET /api/households/{householdId}/shared/transactions`
  - shared transactions for household members
  - query: `month`, `year`, `page`, `size`
  - member or owner access required
  - `PRO` only

- `GET /api/households/{householdId}/shared/reports/summary`
  - shared summary report for household members
  - query: `month`, `year` or custom range
  - member or owner access required
  - `PRO` only

- `GET /api/households/{householdId}/shared/budgets/status`
  - shared budget status across household members
  - query: `month`, `year`
  - member or owner access required
  - `PRO` only

### Notifications

- `GET /api/notifications`
  - returns list of `NotificationResponse`

- `POST /api/notifications/{id}/read`
  - marks notification as read
  - returns `204`

- `POST /api/notifications/email-stub`
  - body: `NotificationEmailStubRequest`
  - sends notification email via configured provider
  - returns `204`

### CSV Import + Templates

- `POST /api/import/csv`
  - multipart form-data:
    - `type`: `GENERIC | BKASH | NAGAD` (optional, default `GENERIC`)
    - `file`: CSV file (required)
  - returns `CsvImportResponse` (`imported`, `skipped`, `errors`)

- `GET /api/import/templates/csv?type=GENERIC`
  - `type`: `GENERIC | BKASH | NAGAD`
  - returns downloadable template CSV

## Main Config Keys

- Security/JWT:
  - `app.security.allowed-origins`
  - `app.security.jwt.access-token-minutes`
  - `app.security.jwt.refresh-token-days`
  - `app.security.jwt.secret`
  - `app.security.jwt.cookie-secure`

- Billing:
  - `app.billing.upgrade-mock-enabled`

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
  - `app.mail.from`
  - `app.mail.retry.max-attempts`
  - `app.mail.retry.backoff-ms`
  - `app.mail.reset-link-base-url`
  - `app.mail.resend.base-url`
  - `app.mail.resend.api-key`
  - `app.mail.sendgrid.base-url`
  - `app.mail.sendgrid.api-key`

- Currency:
  - `app.currency.enabled`
  - `app.currency.base-url`
  - `app.currency.api-key`
  - `app.currency.base-currency`
  - `app.currency.sync-cron`
  - `app.currency.timeout-seconds`
