# Currency Sync Setup

This project supports daily exchange-rate sync and DB-persisted currency conversion.

## Enable Live Sync

Set these backend environment variables:

- `CURRENCY_SYNC_ENABLED=true`
- `CURRENCY_API_KEY=<your_api_key>` (optional, depends on provider)
- `CURRENCY_BASE_URL=https://open.er-api.com` (or another provider URL)

Optional settings:

- `CURRENCY_BASE_CURRENCY=USD`
- `CURRENCY_SYNC_CRON=0 15 0 * * *` (daily at 00:15 server time)
- `CURRENCY_TIMEOUT_SECONDS=20`

## How It Works

- Scheduler fetches rates daily and stores them in DB tables:
  - `exchange_rate_snapshot`
  - `exchange_rate_item`
- Dashboard/report conversion uses stored rates by transaction date.
- If live rates are unavailable, backend falls back to fixed-rate conversion.

## Observability

- Backend status endpoint:
  - `GET /api/system/currency-sync/status`
  - returns enabled flag, provider URL, base currency, last rate date, last successful sync time, and last error.
- Frontend debug page:
  - `/dev/system`
  - includes currency sync status card (no direct DB access needed).

## User Currency Change

Users can change app default currency from **Profile** page (`/profile`) using the currency dropdown and save.
