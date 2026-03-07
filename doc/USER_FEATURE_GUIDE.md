# FinVista User Feature Guide

This guide explains every feature in simple language: what it does and how a user uses it.

## 1) Authentication

What this feature is:

- It protects your personal finance data so only you can access it.

How users use it:

- Register with name, email, password.
- Log in with email and password.
- Log out from the app menu.
- If password is forgotten, request reset email and set a new password from the reset link.
- Optionally register with a referral code from a friend link.

## 1.1) First-Run Onboarding

What this feature is:

- A guided setup flow so new users can start with the right preferences and budgets.

How users use it:

- After first login/register, user is redirected to `/onboarding`.
- Set name, currency, and language.
- Add starter category budgets.
- Optionally enable sample data mode for demo transactions.
- Finish setup to unlock the full app navigation.
- Existing users can re-run onboarding from Profile (`Run onboarding again`) to reconfigure setup.

## 2) Profile Settings

What this feature is:

- Your personal app preferences.

How users use it:

- Update full name.
- Choose default currency from dropdown.
- Choose language (`English` or `Bangla`).
- See current plan (`FREE` or `PRO`) and upgrade from profile.
- Upgrade now starts a checkout session flow (mock/local or real provider callback).

## 3) Transactions

What this feature is:

- The main place to record money in and money out.

How users use it:

- Add income, expense, or transfer.
- Edit or delete wrong entries.
- Filter by month/date/category/type/search text.
- Pick source account and destination account for transfers.
- Upload receipt files (`jpg/png/webp/pdf`) and open them later from transaction history.

## 4) Categories

What this feature is:

- Labels that organize your spending and income (Food, Rent, Salary, etc.).

How users use it:

- Use default categories.
- Create custom categories with icon and color.
- Edit/delete custom categories.

## 5) Dashboard

What this feature is:

- Your quick finance overview screen.

How users use it:

- See current balance, income, expense, savings rate.
- Check recent transactions.
- View charts for category split and trends.
- Use quick-add transaction button.
- Request AI insights manually when needed.

## 6) Reports

What this feature is:

- Period-based summary of your financial activity.

How users use it:

- On FREE plan: use monthly report view.
- On PRO plan: use custom date range and export options.
- View totals and category breakdown.
- Export CSV/PDF if plan allows.

## 7) AI Insights

What this feature is:

- Smart suggestions based on your recent transactions.

How users use it:

- Press the insights button when needed (not auto-loaded).
- Read short coaching cards in English and Bangla.
- Refresh insights manually.
- Upgrade to PRO to unlock insights.
- See extra AI value on dashboard:
  - actionable tasks with direct page links
  - cashflow forecast with risk level
  - anomaly detection for unusually high expenses

## 8) Multi-currency

What this feature is:

- Support for money records in different currencies.

How users use it:

- Save transaction with its original currency.
- Set default currency in profile.
- See summaries converted to default currency.

## 9) Accounts / Wallets

What this feature is:

- Separate money containers like cash, bank, mobile wallet.

How users use it:

- Create wallets/accounts.
- Set one as default.
- Select account when creating transactions.
- Use source and destination accounts for transfers.

## 10) Budgets

What this feature is:

- Monthly spending limits per category.

How users use it:

- Set budget amount for a category and month.
- Track used amount and remaining amount.
- Get alerts when nearing limits.

## 11) Recurring Transactions

What this feature is:

- Automatic repeating entries (rent, salary, subscriptions).

How users use it:

- Create recurring rules with frequency.
- Run due recurring items manually (scheduled processing can also run).
- See generated transactions in normal transaction list.

## 12) Savings Goals

What this feature is:

- Target-based saving tracker.

How users use it:

- Create a goal with target amount and optional target date.
- Add contributions over time.
- Track progress until completion.

## 13) Household Sharing

What this feature is:

- Shared finance space for family/couple/roommates.

How users use it:

- Upgrade to PRO to use household features.
- Create a household and add members by email.
- Owner can remove members.
- Owner can set member permissions for what they can see (transactions, reports, budgets).
- Members can view shared transactions, shared reports, and shared budget status.

## 14) Notifications

What this feature is:

- Important alerts and reminders inside the app and by email.

How users use it:

- Open notifications page.
- Read budget alerts, goal updates, and system notices.
- Mark notifications as read.
- Filter notifications by type or unread-only.
- Control email notification preferences per event type.
- Receive email notifications when enabled/configured.

## 15) CSV Import

What this feature is:

- Fast way to bring existing transaction history into FinVista.

How users use it:

- Download template CSV.
- Fill data in correct format.
- Upload CSV with selected type (`GENERIC`, `BKASH`).

## 16) PWA Experience

What this feature is:

- Installable web app behavior like a mobile app.

How users use it:

- Install app from browser prompt.
- Open it from home screen.
- See offline indicator when connection is down.
- When offline, write actions are queued and synced automatically after reconnection.

## 17) Pricing Page

What this feature is:

- A clear page that shows FREE vs PRO and monthly cost.

How users use it:

- Open the `Pricing` page from top navigation.
- Compare plan highlights side-by-side.
- If not logged in, click `Get Started Free` to register.
- If logged in, click `Upgrade to Pro` to start upgrade flow.

## 18) Admin Dashboard

What this feature is:

- Internal business operations panel for monitoring and controlling the app.

How users use it:

- Open the `Admin` page (authenticated user with `ADMIN` role).
- Login with an account that has `ADMIN` role and load:
  - business overview metrics
  - user list search
  - audit logs
  - email delivery logs
  - runtime config snapshot
- Manage per-user plan/feature overrides from plan override section.

## 19) Referrals & Invites

What this feature is:

- A growth and invite loop where users share referral links and track successful signups.

How users use it:

- Open profile and copy referral link/code.
- Share link with friends.
- Friend registers with the code (auto-filled from URL if present).
- Referrer sees successful referral count in profile.

## 20) Scheduled Report Emails (Pro)

What this feature is:

- Automatic report delivery to email on daily/weekly/monthly schedule.

How users use it:

- Open reports page.
- Select report template + frequency + recipient email.
- Create schedule.
- Pause/resume or delete schedule later from the same page.

## 21) Freelancer Tax Summary (Pro)

What this feature is:

- Yearly freelancer-income analytics with reserve suggestion for tax planning.

How users use it:

- Open reports page on Pro plan.
- View yearly freelance income, monthly average, and estimated reserve amount.

## 22) Privacy Controls

What this feature is:

- User self-service controls for data rights.

How users use it:

- Open `Profile`.
- Click `Export my data` to download a JSON snapshot.
- Click `Delete account` and confirm to close the account permanently.

## 23) Legal and Support Pages

What this feature is:

- Public pages that improve trust and reduce user confusion.

How users use it:

- Open `Privacy` to understand data handling.
- Open `Terms` to review product usage conditions.
- Open `Support` to submit and track support tickets directly in-app.

## 24) In-App Support Tickets

What this feature is:

- A full feedback/helpdesk flow inside FinVista without leaving the app.

How users use it:

- Open `Support`.
- Fill subject, category, priority, and message.
- Submit ticket.
- Track status changes (`OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`) in the same page.
- Read admin reply notes when support team updates ticket.
- See assigned support owner, tags, and SLA due time when available.
- Receive email update when support status/reply changes.

## 25) Weekly Progress and Habit Coach

What this feature is:

- A personal consistency layer that helps users build a daily money-tracking habit.

How users use it:

- Open Dashboard to see:
  - weekly income/expense/net snapshot
  - top expense category
  - a short coaching tip in English/Bangla
  - current streak and longest streak
  - habit badge level
- Use these cards as a weekly checkpoint to stay consistent.

## 26) Trust and Retention Signals

What this feature is:

- A transparency layer that shows user account safety context and consistency health.

How users use it:

- On Dashboard, users can see:
  - retention risk (how long since last transaction)
  - recommended next action to resume tracking
  - trust signals (httpOnly JWT cookie usage, session tracking, soft-delete protection)
  - Bangladesh-localized money nudge for current period

## 27) Reminder Preferences

What this feature is:

- User controls for engagement reminders, without forcing spammy notifications.

How users use it:

- On Profile page:
  - set timezone
  - enable/disable weekly summary reminders
  - enable/disable inactivity nudges
  - save reminder preferences from profile settings

## 28) Advanced Admin User Management

What this feature is:

- Business-grade admin controls for safe user lifecycle operations.

How users use it:

- Admin opens `Admin` page and:
  - selects any user from list
  - views detailed profile/activity/session stats
  - suspends user with reason (security/compliance cases)
  - reactivates user when issue resolved
  - revokes all active sessions
  - updates role and base plan directly when needed

## 29) User 360 (Privacy-Safe Admin View)

What this feature is:

- A dedicated admin page for a full user lifecycle snapshot with privacy controls.

How users use it:

- Admin clicks `Open 360` from admin user list.
- Before data loads, admin must enter a clear access reason (purpose).
- System only shows operationally necessary fields (masked email + aggregated stats).
- Every User 360 open is recorded in audit logs (`ADMIN_USER_360_VIEWED`) with purpose text.
