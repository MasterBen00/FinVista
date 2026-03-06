# FinVista Phase 2 Features

This file documents the implemented Phase 2 scope and where each feature lives.

For purpose/behavior details of each feature, see `FEATURE_DETAILS.md`.

## Backend Modules

- Accounts/wallets: `/api/accounts`
- Budgets and alerts: `/api/budgets`
- Savings goals: `/api/goals`
- Recurring transactions: `/api/recurring`
- Household sharing: `/api/households`
- Notifications: `/api/notifications`
- CSV import and templates: `/api/import/csv`, `/api/import/templates/csv`

## Frontend Pages

- `/accounts`
- `/budgets`
- `/goals`
- `/recurring`
- `/household`
- `/notifications`
- `/import`

## Data Model

Main schema additions were introduced in:

- `V8__create_phase2_core_tables.sql`

Tables:

- `account_wallet`
- `budget_plan`
- `savings_goal`
- `recurring_transaction`
- `household`
- `household_member`
- `app_notification`

Transaction table changes:

- `transaction_entry.account_id`
- `transaction_entry.to_account_id`

## Notes

- Transfer is now account-linked through IDs (not only text placeholders).
- CSV import supports `GENERIC`, `BKASH`, and `NAGAD`.
- Email notifications are currently implemented as a stub endpoint for future provider integration.
