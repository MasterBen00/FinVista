# Monitoring and Alerting Baseline

## Purpose

This document defines the minimum production observability setup for FinVista.

## Exposed Metrics Endpoints

- `GET /actuator/health`
- `GET /actuator/info`
- `GET /actuator/metrics`
- `GET /actuator/prometheus`

Configured by:

- `management.endpoints.web.exposure.include=health,info,metrics,prometheus`
- `management.endpoint.health.show-details=when_authorized`
- `management.endpoint.health.roles=ADMIN`
- `management.metrics.tags.application=${spring.application.name}`

## Recommended Prometheus Alerts

1. High API error rate:
   - 5xx ratio > 2% for 5 minutes.
2. Elevated latency:
   - p95 request duration > 800ms for 10 minutes.
3. Background job failures:
   - recurring sync, currency sync, report scheduler failures.
4. Email delivery failure spike:
   - failed delivery count increase beyond baseline.
5. AI provider failures:
   - insight status unhealthy or sustained failover.

## Recommended Dashboards

- API traffic + latency by endpoint
- Auth flow success/failure rates
- AI provider health/cost usage
- Email delivery funnel (`SENT` -> `DELIVERED` / `FAILED`)
- Currency sync status
- Database and JVM resources

## Logging Requirements

- Never log passwords, JWTs, refresh tokens, or raw secrets.
- Correlate request failures with trace IDs.
- Keep audit logs for sensitive actions (already enabled in app).
