# Documentation Workflow

This project follows "docs with code" from now on.

## Required on Every Feature Change

1. Update `doc/FEATURES_IMPLEMENTED.md`.
2. Update `doc/API_ENDPOINTS.md` if backend contract changed.
3. Update `doc/FRONTEND_ROUTES.md` if route/UI behavior changed.
4. Update `doc/USER_FEATURE_GUIDE.md` with natural-language "what it is + how users use it".
5. Update a focused doc if needed (example: `doc/CURRENCY_SYNC.md`).

## Required on Bug Fixes

1. If behavior changed, update affected doc sections.
2. If endpoint validation/error behavior changed, update API docs.

## Release Notes Style

Use short factual entries:

- what changed
- where it changed (endpoint/page)
- any new env/config key

## Definition of Done (Docs)

A feature is not done until docs are updated in the same change set.
