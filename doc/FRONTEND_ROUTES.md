# FinVista Frontend Routes

Frontend base (local): `http://localhost:3000`

## Route Guards

- `auth` middleware:
  - used on protected pages
  - if not authenticated, redirects to `/login`
- `guest` middleware:
  - used on auth pages (`/login`, `/register`)
  - if authenticated, redirects to `/dashboard`

## Main Pages

- `/login`
  - Login form with client-side validation
- `/register`
  - Registration form with client-side validation
- `/dashboard` (protected)
  - Summary cards
  - Recent transactions
  - Category pie + trend line charts
  - Quick add transaction modal
  - AI insights (manual load button)
  - AI provider health badge
- `/transactions` (protected)
  - List + filters + pagination
  - Create/update/delete transaction form
  - Transfer fields (`fromAccount`, `toAccount`) for `TRANSFER`
- `/categories` (protected)
  - Manage custom categories
  - Default categories shown as locked
- `/reports` (protected)
  - Summary generation
  - CSV/PDF export
  - Chart visualizations (category + income/expense)
  - Explicit summary currency label
- `/profile` (protected)
  - Update profile fields and default currency dropdown
  - Language selection (`en`, `bn`)
  - Shows current plan (`FREE`/`PRO`)
  - Link to dev/system debug page
- `/dev/system` (protected, hidden operational page)
  - AI status card
  - AI failover chain and plan quota details
  - Currency sync status card

## Shared UI Behavior

- Top navigation is in `app/layouts/default.vue`
- Theme switcher supports `system`, `light`, `dark`
- Header includes:
  - offline badge when connection is down
  - install button when PWA install prompt is available
- API calls use composables and cookie auth (`credentials: include`)
- API composable auto-handles CSRF:
  - fetches `/api/auth/csrf` when needed
  - sends `X-XSRF-TOKEN` for unsafe requests
- Auth state uses Pinia store with persisted state plugin
