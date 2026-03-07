# FinVista Feature Details

This document explains each implemented feature in practical terms: why it exists, how users use it, and what to watch out for.

## Phase 1 (MVP) Features

### 1. Authentication and Profile

Purpose:

- Keep financial data private and user-specific.
- Provide secure login sessions without exposing tokens to frontend JavaScript.

How it works:

- User registers or logs in with email/password.
- Backend sets httpOnly cookies for access token and refresh token.
- CSRF token is handled separately for unsafe methods (`POST`, `PUT`, `DELETE`).
- Profile lets user update full name, default currency, and language.
- Password reset uses one-time token flow:
  - request reset
  - receive email link
  - confirm token with new password

Why it matters:

- Strong baseline security for a finance app.
- Language and currency defaults personalize all downstream features.

### 2. Transactions

Purpose:

- Core ledger of income, expense, and transfer records.

How users use it:

- Create, view, edit, delete transactions.
- Filter by date/month/year/category/type/text search.
- Add quickly from dashboard modal.
- Use source and destination account fields for transfers.

Why it matters:

- Every dashboard metric, report, insight, budget, and account balance depends on transaction quality.

Current limits:

- Receipt file uploads are supported (`jpg/png/webp/pdf`) with secure authenticated access links.

### 3. Categories

Purpose:

- Organize transactions into meaningful groups (Food, Rent, Salary, etc.).

How it works:

- Default categories are seeded and protected.
- Users can create custom categories with color and icon.

Why it matters:

- Enables cleaner analytics, budget controls, and report breakdowns.

### 4. Dashboard

Purpose:

- Give users a fast financial snapshot without opening multiple pages.

What it shows:

- Current balance/net
- Current month income/expense/savings rate
- Recent transactions
- Category pie chart
- Monthly income vs expense trend

Why it matters:

- Daily decision dashboard where users can spot overspending quickly.

### 5. AI Insights

Purpose:

- Convert raw transactions into practical coaching suggestions.

How it works:

- User clicks button to request insights (not auto-fetched to control cost).
- Backend analyzes recent transactions and calls configured AI provider.
- Output is bilingual (`textEn`, `textBn`) with short actionable cards.

Reliability and cost controls:

- Provider failover order
- Health and status endpoint
- Per-user cooldown, window cap, daily cap
- Plan-aware limits (`FREE`, `PRO`)

Plan policy:

- AI insights are Pro-only.

Why it matters:

- Users get understandable guidance, not just raw numbers.

### 6. Reports

Purpose:

- Produce structured summaries for review, planning, and sharing.

What users can do:

- Generate monthly summaries (all plans)
- Generate custom range summaries (Pro)
- Export CSV/PDF (Pro)

Why it matters:

- Moves from tracking to decision-ready reporting.

### 7. Multi-currency (MVP)

Purpose:

- Support users earning/spending in different currencies while preserving a default base view.

How it works:

- Each transaction stores its own currency.
- Backend converts for summaries/reports using synced exchange rates.
- Profile default currency controls primary display context.

Why it matters:

- Essential for freelancers and international transactions.

### 8. UI/UX + PWA

Purpose:

- Make finance tracking easy enough for daily habit use.

What is included:

- Responsive layout
- Light/dark/system theme
- Loading states and toasts
- PWA install support
- Offline indicator

Why it matters:

- Consistency and speed improve retention and trust.

### 9. Freemium and Billing

Purpose:

- Control paid capabilities while keeping a useful free core.

How it works:

- Backend enforces plan checks for paid features.
- Frontend shows locked-state messaging and upgrade CTA.
- Mock upgrade/downgrade endpoints allow testing flow before real payment integration.

Why it matters:

- Prevents client-only bypass and supports future monetization.

## Phase 2 Features

### 1. Accounts / Wallets (Real Multi-account)

Purpose:

- Represent real money containers separately (cash, bank, mobile wallet, etc.).

How it works:

- Users create accounts/wallets with type and opening balance.
- One account can be marked default.
- Transactions reference account IDs.
- Transfer uses source and destination account IDs.

Why it matters:

- Accurate per-account balances and true transfer modeling.

### 2. Budgets per Category + Alerts

Purpose:

- Set spending limits and receive early warnings.

How it works:

- Users set budget amount by category and month/year.
- System calculates spent vs limit and remaining amount.
- Alert check endpoint can create notifications at threshold.

Why it matters:

- Prevents surprise overspending and improves discipline.

### 3. Recurring Transactions

Purpose:

- Automate repetitive entries (rent, salary, subscriptions).

How it works:

- User defines recurring rule (frequency, amount, category, account).
- Due rules are converted into actual transactions by run endpoint/scheduler.

Why it matters:

- Reduces manual entry burden and missed records.

### 4. Savings Goals

Purpose:

- Turn savings intent into trackable progress.

How it works:

- Users create goal with target amount and deadline.
- Contributions increase progress.
- Goal auto-completes at target and generates notification.

Why it matters:

- Encourages consistent saving behavior with visible milestones.

### 5. CSV Import (Generic + bKash)

Purpose:

- Onboard existing transaction history quickly.

How it works:

- Upload CSV with parser type (`GENERIC`, `BKASH`).
- Import response reports imported/skipped/error counts.
- Templates are downloadable for correct format.

Why it matters:

- Removes migration friction for new users.

### 6. Household / Family Sharing

Purpose:

- Let a group manage shared finances under household boundaries.

What household means:

- A logical group of users (family, roommates, couple) with membership roles.
- Owner manages membership.

Sharing rules implemented:

- Household module is Pro-only.
- Owner can add/remove members.
- Member or owner can view shared transactions, shared report summary, and shared budget status.

Why it matters:

- Supports shared financial planning with explicit access boundaries.

### 7. Notifications (In-app + Email)

Purpose:

- Surface important events without requiring users to manually check every page.

Current event examples:

- Budget threshold alerts
- Savings goal completion
- System notices

How it works:

- In-app notifications list endpoint
- Mark-as-read endpoint
- Email sending via provider abstraction:
  - `console`
  - `smtp`
  - `resend`
  - `sendgrid`
- Retry/backoff for transient delivery failures

Why it matters:

- Timely nudges improve financial behavior and engagement.

## Cross-feature Dependency Notes

- Transactions are the source of truth for dashboard/report/insight/budget/account logic.
- Accounts improve transfer correctness and balance reporting.
- Notifications amplify budgets/goals/recurring usefulness.
- Currency conversion affects dashboard/report totals and should be monitored via currency sync status.
- Plan checks are enforced on backend and mirrored in UI for consistent behavior.
