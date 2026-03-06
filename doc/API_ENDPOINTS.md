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
  - returns: `{ message }` (stub flow)

- `GET /actuator/health`
  - returns service health

Auth rate limit (IP + path bucket):

- Applied on:
  - `/api/auth/login`
  - `/api/auth/register`
  - `/api/auth/refresh`
  - `/api/auth/password-reset/request`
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
  - transfer-specific:
    - `fromAccount` and `toAccount` required when `type=TRANSFER`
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

- `GET /api/reports/export/csv`
  - same filters as summary
  - returns downloadable `text/csv`

- `GET /api/reports/export/pdf`
  - same filters as summary
  - returns downloadable PDF bytes

### AI Insights

- `GET /api/insights?days=60`
  - `days` must be between `30` and `90`
  - returns array of:
    - `{ title, textEn, textBn, emoji }`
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

## Main Config Keys

- Security/JWT:
  - `app.security.allowed-origins`
  - `app.security.jwt.access-token-minutes`
  - `app.security.jwt.refresh-token-days`
  - `app.security.jwt.secret`
  - `app.security.jwt.cookie-secure`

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

- Currency:
  - `app.currency.enabled`
  - `app.currency.base-url`
  - `app.currency.api-key`
  - `app.currency.base-currency`
  - `app.currency.sync-cron`
  - `app.currency.timeout-seconds`
