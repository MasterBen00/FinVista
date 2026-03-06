# FinVista Documentation

This folder is the source of truth for what has been implemented so far.

## Files

- `API_ENDPOINTS.md`: backend API contract (routes, auth, request/response shapes)
- `SECURITY_AUTH.md`: JWT, CSRF, refresh rotation and security behavior
- `FEATURES_IMPLEMENTED.md`: feature checklist with status and notes
- `FRONTEND_ROUTES.md`: Nuxt pages, guards, and main UI behavior
- `CURRENCY_SYNC.md`: exchange-rate sync setup and behavior
- `DOCUMENTATION_WORKFLOW.md`: rule for documenting every new feature/change

## Documentation Rule (Effective Now)

For every new feature or behavior change, update docs in the same change set:

1. Update `FEATURES_IMPLEMENTED.md` if scope/status changed.
2. Update `API_ENDPOINTS.md` if any endpoint/request/response changed.
3. Update `FRONTEND_ROUTES.md` if UI route behavior changed.
4. Add or update a focused doc file (like `CURRENCY_SYNC.md`) if needed.
