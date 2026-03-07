# VPS Postgres to Managed Postgres Migration Runbook

This runbook documents how to migrate FinVista from a self-hosted PostgreSQL on VPS to a managed PostgreSQL service with minimal risk.

## Scope

- Source: PostgreSQL running on your VPS
- Target: Managed PostgreSQL (for example Neon, Supabase, RDS, DigitalOcean Managed DB)
- App: `finvista-backend` (Spring Boot + Flyway)

## Preconditions

1. Current app version is stable in production.
2. Backups are already working on VPS DB.
3. You can schedule a short maintenance window.
4. You have tested this flow in staging at least once.

## 1) Prepare Managed DB

1. Create managed DB instance with:
   - PostgreSQL version compatible with current source version
   - SSL enabled
   - Strong DB user/password
2. Configure DB network rules:
   - Allow only backend server outbound IP
   - Do not expose to open internet if provider supports private networking
3. Create empty target database (same encoding/locale defaults).

## 2) Freeze App Writes (Maintenance Mode)

During cutover, block writes to avoid data drift.

Options:

1. Temporarily stop backend app.
2. Or put app in maintenance mode (read-only/blocked writes).

Recommended: stop backend for clean cutover.

## 3) Take Final Source Backup

Run on VPS:

```bash
pg_dump -h 127.0.0.1 -U <source_user> -d <source_db> -Fc -f finvista_prod_final.dump
```

Also take globals if needed (roles/extensions):

```bash
pg_dumpall -g -h 127.0.0.1 -U <source_user> > finvista_globals.sql
```

## 4) Restore to Managed DB

If roles/extensions are required, apply them first on target (provider permitting).

Restore dump:

```bash
pg_restore -h <managed_host> -U <managed_user> -d <managed_db> --clean --if-exists --no-owner finvista_prod_final.dump
```

## 5) Switch Backend Configuration

Update backend env vars only (no code change):

- `DB_URL=jdbc:postgresql://<managed_host>:5432/<managed_db>?sslmode=require`
- `DB_USERNAME=<managed_user>`
- `DB_PASSWORD=<managed_password>`

Keep the same:

- `SPRING_PROFILES_ACTIVE=prod`
- `JWT_SECRET`, `COOKIE_SECURE`, `ALLOWED_ORIGINS`, and other prod env vars

## 6) Startup Validation + Flyway

Start backend and verify:

1. App starts successfully.
2. Flyway reports schema up-to-date (or applies pending migrations cleanly).
3. No Hibernate validation errors.

## 7) Post-Cutover Verification

Run critical checks:

1. Login + remember-me flow
2. Create/edit/delete transaction
3. Dashboard/report loading
4. Support ticket flow
5. Admin page access

Check metrics/logs:

1. DB connection errors = none
2. Error rate baseline normal
3. P95 latency acceptable

## 8) Rollback Plan

If major issue occurs:

1. Stop backend.
2. Restore previous `DB_URL/DB_USERNAME/DB_PASSWORD` (VPS DB).
3. Restart backend.
4. Re-open app traffic.

Important:

- Keep VPS DB untouched for at least 7 days after migration.
- Keep final cutover dump securely stored.

## 9) After Successful Migration

1. Enable managed DB automated backups + retention policy.
2. Set DB alerts (storage, connections, CPU, slow queries).
3. Remove unnecessary public access rules.
4. Document final architecture and credentials rotation schedule.

## Suggested Minimal Timeline

1. `T-7d`: staging rehearsal.
2. `T-1d`: announce maintenance window.
3. `T`: freeze writes, dump, restore, switch env, verify.
4. `T+1d`: increased monitoring.
5. `T+7d`: decommission VPS DB (optional, after confidence).
