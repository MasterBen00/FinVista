# FinVista Frontend Routes

Frontend base (local): `http://localhost:3000`

## Route Guards

- `auth` middleware:
  - used on protected pages
  - if not authenticated, redirects to `/login`
- `guest` middleware:
  - used on auth pages (`/login`, `/register`, `/forgot-password`, `/reset-password`)
  - if authenticated, redirects to `/dashboard`

## Main Pages

- `/login`
  - Login form with client-side validation
  - Link to forgot password flow
- `/register`
  - Registration form with client-side validation
- `/forgot-password`
  - Request password reset email
- `/reset-password`
  - Set new password using reset token
- `/dashboard` (protected)
  - Summary cards
  - Recent transactions
  - Category pie + trend line charts
  - Quick add transaction modal
  - AI insights (manual load button)
  - AI provider health badge
  - Pro gate + checkout-based upgrade CTA when insights are locked
- `/pricing`
  - Public FREE vs PRO comparison page
  - Shows monthly price and plan highlights
  - Supports upgrade CTA for authenticated users
- `/transactions` (protected)
  - List + filters + pagination
  - Create/update/delete transaction form
  - Transfer fields (`accountId`, `toAccountId`) for `TRANSFER`
- `/categories` (protected)
  - Manage custom categories
  - Default categories shown as locked
- `/accounts` (protected)
  - Create/update/delete wallets/accounts
  - Set account metadata (type/default/opening balance)
- `/budgets` (protected)
  - Budget CRUD
  - Monthly budget status view
  - Trigger budget alert check
- `/goals` (protected)
  - Savings goals CRUD
  - Contribution action
- `/recurring` (protected)
  - Recurring rule CRUD
  - Manual run for due items
- `/household` (protected)
  - Pro-only page behavior with upgrade CTA for FREE users
  - Household create/list
  - Add/remove members
  - Owner can update member permissions (transactions/reports/budgets)
  - Shared snapshot (transactions/reports/budget status)
- `/notifications` (protected)
  - In-app notifications list
  - Filter by type and unread-only
  - Mark as read
  - Email preferences toggles by event type
  - Manual email send action
- `/import` (protected)
  - Upload CSV imports (`GENERIC`, `BKASH`, `NAGAD`)
  - Download CSV templates
- `/reports` (protected)
  - Summary generation
  - CSV/PDF export
  - Chart visualizations (category + income/expense)
  - Explicit summary currency label
  - Pro gate for custom range and exports
- `/admin` (protected)
  - Admin dashboard for business operations
  - Requires authenticated user with `ADMIN` role
  - Overview KPIs, users, audit logs, email delivery logs, runtime config
  - Plan policy override section for per-user controls
- `/profile` (protected)
  - Update profile fields and default currency dropdown
  - Language selection (`en`, `bn`)
  - Shows current plan (`FREE`/`PRO`)
  - Upgrade CTA
  - Link to dev/system debug page
- `/dev/system` (protected, hidden operational page)
  - AI status card
  - AI failover chain and plan quota details
  - Currency sync status card
  - Retention and backup policy status card
  - Admin plan override panel (requires admin key)

## Shared UI Behavior

- Top navigation is in `app/layouts/default.vue`
- Navigation dropdown groups use controlled open/close state
  - outside click closes open menus
  - opening one group closes others
  - Escape key closes active menu
- Theme switcher supports `system`, `light`, `dark`
- Header includes:
  - offline badge when connection is down
  - install button when PWA install prompt is available
- API calls use composables and cookie auth (`credentials: include`)
- API composable auto-handles CSRF:
  - fetches `/api/auth/csrf` when needed
  - sends `X-XSRF-TOKEN` for unsafe requests
- Auth state uses Pinia store with persisted state plugin
