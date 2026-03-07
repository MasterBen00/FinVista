# Email Delivery Setup

This app now supports real email delivery (no stub-only mode in API usage).

## Supported Providers

- `console` (dev fallback)
- `smtp`
- `resend`
- `sendgrid`

Provider order is controlled by:

- `app.mail.provider`
- `app.mail.failover-order` (comma separated)

If the active provider fails, FinVista retries and fails over to the next provider.

## Required Environment Variables

Base:

- `MAIL_PROVIDER` (`resend|sendgrid|smtp|console`)
- `MAIL_FROM` (verified sender)
- `MAIL_RETRIES` (default `3`)
- `MAIL_RETRY_BACKOFF_MS` (default `750`)
- `MAIL_WEBHOOK_SECRET` (optional but recommended)

Resend:

- `MAIL_RESEND_API_KEY`
- `MAIL_RESEND_BASE_URL` (default `https://api.resend.com`)

SendGrid:

- `MAIL_SENDGRID_API_KEY`
- `MAIL_SENDGRID_BASE_URL` (default `https://api.sendgrid.com`)

SMTP:

- Configure standard Spring Mail env vars (`SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, etc.)

## Webhook

- Endpoint: `POST /api/email/webhook/{provider}`
- Optional signature header: `X-Email-Signature`
- Events update `email_delivery.status` (`DELIVERED`, `BOUNCED`, `FAILED`)

## Admin Monitoring

Use admin endpoints:

- `GET /api/admin/email-deliveries`
- `GET /api/admin/overview` (failed email count)

## Notes

- Password reset and scheduled report emails use this same delivery pipeline.
- For production, keep `MAIL_PROVIDER=console` disabled.

