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
  - Link to dev/system debug page
- `/dev/system` (protected, hidden operational page)
  - AI status card
  - Currency sync status card

## Shared UI Behavior

- Top navigation is in `app/layouts/default.vue`
- Theme switcher supports `system`, `light`, `dark`
- API calls use composables and cookie auth (`credentials: include`)
- Auth state uses Pinia store with persisted state plugin

