# FinVista

FinVista is an intelligent personal finance and expense tracker focused on students, freelancers, and young professionals (with strong Bangladesh-first UX support).

## Overview

FinVista helps users:

- Track income, expense, and transfer transactions
- Analyze spending with dashboards and reports
- Get bilingual AI insights (English + Bangla)
- Manage budgets, recurring transactions, savings goals, accounts, and household sharing
- Use a freemium model (`FREE` / `PRO`) with plan-based feature gates

## Monorepo Structure

```text
finvista/
├── finvista-backend/   # Spring Boot API (Java, Gradle)
├── finvista-frontend/  # Nuxt 3 web app
├── doc/                # Project documentation
└── README.md
```

## Tech Stack

### Backend

- Java 25
- Spring Boot 4
- Gradle
- Spring Web, Data JPA, Security, Validation
- PostgreSQL
- Flyway migrations
- JWT cookie auth + CSRF protection

### Frontend

- Nuxt 3 (SSR + Nitro)
- Vue 3 + TypeScript
- Pinia state management
- Nuxt UI + Tailwind CSS
- PWA support

## Quick Start

## 1) Backend

```powershell
cd finvista-backend
./gradlew.bat bootRun
```

Backend default local URL: `http://localhost:8080`

## 2) Frontend

```powershell
cd finvista-frontend
npm install
npm run dev
```

Frontend default local URL: `http://localhost:3000`

## Admin Access

Admin is role-based (no `X-Admin-Key`).

Set one or more bootstrap admin emails, then restart backend:

```powershell
$env:ADMIN_EMAILS="admin@example.com"
```

For details: [`doc/ADMIN_SETUP.md`](./doc/ADMIN_SETUP.md)

## Documentation

See [`doc/README.md`](./doc/README.md) for full docs index.

Key docs:

- [`doc/API_ENDPOINTS.md`](./doc/API_ENDPOINTS.md)
- [`doc/API_DOCS_TOOLING.md`](./doc/API_DOCS_TOOLING.md)
- [`doc/FEATURES_IMPLEMENTED.md`](./doc/FEATURES_IMPLEMENTED.md)
- [`doc/USER_FEATURE_GUIDE.md`](./doc/USER_FEATURE_GUIDE.md)
- [`doc/SECURITY_AUTH.md`](./doc/SECURITY_AUTH.md)
- [`doc/HOSTINGER_PROD_DEPLOY.md`](./doc/HOSTINGER_PROD_DEPLOY.md)

## Current Status

MVP + Phase 2 major modules are implemented (auth, transactions, categories, dashboard, reports, AI insights, plans, households, budgets, recurring, goals, notifications, CSV import, admin ops).

## Production Deployment Notes

- Backend production env template: [`finvista-backend/.env.example`](./finvista-backend/.env.example)
- Frontend production env template: [`finvista-frontend/.env.example`](./finvista-frontend/.env.example)
- Hostinger production checklist: [`doc/HOSTINGER_PROD_DEPLOY.md`](./doc/HOSTINGER_PROD_DEPLOY.md)
