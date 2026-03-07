# API Docs Tooling (OpenAPI + Swagger + Redoc)

This project now uses OpenAPI generation directly from the Spring Boot backend.

## What is implemented

- OpenAPI spec endpoint:
  - `GET /v3/api-docs` (JSON)
  - `GET /v3/api-docs.yaml` (YAML)
- Interactive Swagger UI:
  - `GET /swagger-ui.html`
  - `GET /swagger-ui/**`
- Frontend Redoc-style page:
  - `GET /api-docs` (Nuxt route, consumes backend OpenAPI spec)
- Security-gated access:
  - `app.security.public-api-docs=true` -> public docs
  - `app.security.public-api-docs=false` -> admin-only docs access

Current defaults:

- Local/default profile: `PUBLIC_API_DOCS=true`
- Production profile: `PUBLIC_API_DOCS=false`

## Why this stack

- OpenAPI is the source of truth and industry-standard.
- Swagger UI is best for internal testing and quick endpoint exploration.
- Redoc/Redocly is best for polished external developer portal UX.

## Recommended production pattern

1. Keep backend docs private:
   - `PUBLIC_API_DOCS=false`
2. Generate a static OpenAPI artifact from `/v3/api-docs.yaml`.
3. Publish external docs as a separate static portal (Redocly or Docusaurus).

This gives safer ops posture while still having polished docs for partners/integrations.

## Redoc-style portal options

1. Redocly (recommended for polished external docs)
2. Docusaurus + OpenAPI plugin (best for full docs portal + guides + versions)
3. Stoplight Elements (good embedded API references)

## Quick verification

With backend running:

```bash
curl -I http://localhost:8080/v3/api-docs
curl -I http://localhost:8080/swagger-ui.html
```

If docs are private (`PUBLIC_API_DOCS=false`), log in as admin first.
