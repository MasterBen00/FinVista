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
- Admin per-user plan override API (protected by admin key)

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

### 7. bKash / Nagad CSV templates

Status: Implemented

- Template download endpoint with typed variants
- Import parser supports `BKASH` and `NAGAD` mappings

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
