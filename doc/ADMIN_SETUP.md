# FinVista Admin Setup

This guide explains how to grant a user admin access with the current role-based admin model.

## Overview

- Admin access is now based on user role (`ADMIN`), not `X-Admin-Key`.
- All `/api/admin/**` endpoints require an authenticated user with `ADMIN` role.
- Frontend admin page and dev admin controls are also role-gated.

## Grant Admin Role (Bootstrap Method)

Use this when you need to make one or more existing users admin.

1. Make sure the target user is already registered in FinVista.
2. Set `ADMIN_EMAILS` environment variable with email(s).
3. Restart backend application.
4. Login again in frontend with that user.

Example (PowerShell current session):

```powershell
$env:ADMIN_EMAILS="user@example.com"
```

Multiple admins:

```powershell
$env:ADMIN_EMAILS="admin1@example.com,admin2@example.com"
```

## How It Works

- On backend startup, `AdminBootstrapService` reads `ADMIN_EMAILS`.
- For each matching `app_user.email`, role is set to `ADMIN`.
- If an email does not exist in DB yet, backend logs a warning and skips it.

## Verification

After restart and re-login:

- User can open `/admin` page.
- User can call admin endpoints successfully (no forbidden error).
- Non-admin users are redirected away from `/admin`.

## Related Config

- `ADMIN_EMAILS` -> mapped to `app.admin.bootstrap-emails`

## Troubleshooting

- If admin page still hidden:
  - Confirm exact email match in `ADMIN_EMAILS`.
  - Ensure user exists in DB.
  - Restart backend after env change.
  - Logout/login again to refresh role in auth state.

