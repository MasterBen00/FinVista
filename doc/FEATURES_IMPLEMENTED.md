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
- Password reset request endpoint (stub message flow)
- Auth endpoint rate limiting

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
- Transfer placeholders for future multi-account:
  - `fromAccount`
  - `toAccount`
- Transfer validation rules on backend + frontend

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
- Prompt designed for bilingual English + Bangla coach tone
- Output cards: title, text EN, text BN, emoji
- Provider support:
  - Groq
  - OpenAI
  - Gemini
  - Ollama
- Hardening:
  - status endpoint
  - provider failover chain (configured provider then fallback providers)
  - cooldown + window cap + daily cap guardrails
  - plan-aware quotas (`FREE` and `PRO`)
  - last success / last error visibility

### 6. Reports

Status: Implemented

- Summary endpoint with month/year or custom date range
- CSV export
- PDF export with polished layout:
  - summary metric cards
  - top categories section
  - improved transaction table styling
- Reports page visual polish:
  - income/expense trend chart
  - category pie chart
- Summary currency shown explicitly in UI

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
- Loading states and toast-based error/success feedback
- Frontend validations for login/register and transactions
- PWA install support (manifest + service worker registration)
- Offline state indicator in header
- Install button shown when browser emits install prompt
- Hidden debug page for operational status

## Phase 2 (Not Implemented Yet)

- Budgets per category + alerts
- Recurring transactions
- Savings goals
- Multiple real accounts/wallets
- CSV import
- Family sharing
- bKash/Nagad templates
- Notifications
