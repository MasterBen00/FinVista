# FinVista Hostinger Production Deployment Guide

This guide is for deploying FinVista to a Hostinger VPS in production mode.

Target architecture:

- `app.your-domain.com` -> Nuxt frontend
- `api.your-domain.com` -> Spring Boot backend
- PostgreSQL on VPS or managed Postgres
- Nginx as reverse proxy
- SSL via Let's Encrypt

## 1. Prerequisites

1. Hostinger VPS (Ubuntu 22.04+ recommended)
2. DNS control for your domain
3. Two DNS records:
   - `A app.your-domain.com -> VPS_PUBLIC_IP`
   - `A api.your-domain.com -> VPS_PUBLIC_IP`
4. SSH access to VPS

## 2. Prepare VPS

```bash
sudo apt update && sudo apt upgrade -y
sudo apt install -y git curl unzip nginx certbot python3-certbot-nginx ufw
```

Install Java 25 (or your validated JDK version):

```bash
sudo apt install -y openjdk-25-jdk
java -version
```

Install Node 20+:

```bash
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
sudo apt install -y nodejs
node -v
npm -v
```

Optional process manager for frontend:

```bash
sudo npm install -g pm2
```

Enable firewall:

```bash
sudo ufw allow OpenSSH
sudo ufw allow 'Nginx Full'
sudo ufw enable
```

## 3. Clone Project

```bash
cd /opt
sudo git clone <your-repo-url> finvista
sudo chown -R $USER:$USER /opt/finvista
cd /opt/finvista
```

## 4. Backend Production Setup

### 4.1 Environment file

Create `/opt/finvista/finvista-backend/.env` from `.env.example`.

Minimum required:

- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (long random value, min 48 chars)
- `COOKIE_SECURE=true`
- `ALLOWED_ORIGINS=https://app.your-domain.com`
- `PUBLIC_API_DOCS=false`
- `BILLING_RETURN_BASE_URL=https://app.your-domain.com/profile`
- `OPS_ENVIRONMENT=production`
- `OPS_RELEASE=<version>`

If `OPS_ALERTS_ENABLED=true`, set one:

- `OPS_ALERT_ADMIN_EMAILS`
- `OPS_ALERT_SLACK_WEBHOOK_URL`

### 4.2 Build backend

```bash
cd /opt/finvista/finvista-backend
./gradlew test
./gradlew bootJar
ls -lah build/libs
```

Use the exact jar name from `build/libs` in systemd `ExecStart`.

### 4.3 Systemd service (backend)

Create `/etc/systemd/system/finvista-backend.service`:

```ini
[Unit]
Description=FinVista Backend
After=network.target

[Service]
User=www-data
WorkingDirectory=/opt/finvista/finvista-backend
EnvironmentFile=/opt/finvista/finvista-backend/.env
ExecStart=/usr/bin/java -jar /opt/finvista/finvista-backend/build/libs/<your-jar-name>.jar
Restart=always
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

Enable and start:

```bash
sudo systemctl daemon-reload
sudo systemctl enable finvista-backend
sudo systemctl start finvista-backend
sudo systemctl status finvista-backend
```

## 5. Frontend Production Setup

### 5.1 Environment file

Create `/opt/finvista/finvista-frontend/.env`:

```bash
NUXT_PUBLIC_API_BASE_URL=https://api.your-domain.com
```

### 5.2 Build frontend

```bash
cd /opt/finvista/finvista-frontend
npm install
npm run build
```

### 5.3 Run frontend

Option A: PM2 (simple)

```bash
cd /opt/finvista/finvista-frontend
pm2 start .output/server/index.mjs --name finvista-frontend
pm2 save
pm2 startup
```

Option B: systemd service

Create `/etc/systemd/system/finvista-frontend.service`:

```ini
[Unit]
Description=FinVista Frontend
After=network.target

[Service]
User=www-data
WorkingDirectory=/opt/finvista/finvista-frontend
EnvironmentFile=/opt/finvista/finvista-frontend/.env
ExecStart=/usr/bin/node /opt/finvista/finvista-frontend/.output/server/index.mjs
Restart=always
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

Then:

```bash
sudo systemctl daemon-reload
sudo systemctl enable finvista-frontend
sudo systemctl start finvista-frontend
sudo systemctl status finvista-frontend
```

## 6. Nginx Reverse Proxy

Create `/etc/nginx/sites-available/finvista`:

```nginx
server {
    listen 80;
    server_name app.your-domain.com;

    location / {
        proxy_pass http://127.0.0.1:3000;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }
}

server {
    listen 80;
    server_name api.your-domain.com;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

Enable config:

```bash
sudo ln -s /etc/nginx/sites-available/finvista /etc/nginx/sites-enabled/finvista
sudo nginx -t
sudo systemctl reload nginx
```

## 7. SSL Certificates

```bash
sudo certbot --nginx -d app.your-domain.com -d api.your-domain.com
sudo certbot renew --dry-run
```

## 8. Health Checks

Backend:

```bash
curl -I https://api.your-domain.com/actuator/health
```

Frontend:

```bash
curl -I https://app.your-domain.com
```

## 9. Post-Deploy Smoke Tests

1. Register/login/logout works.
2. Remember-me session survives beyond 15 minutes.
3. Transaction create/edit/list works.
4. Dashboard and reports load.
5. Support page/tickets work.
6. Admin page works for admin user.
7. API docs access policy works as intended:
   - `https://api.your-domain.com/v3/api-docs`
   - `https://api.your-domain.com/swagger-ui.html`
   - public only if `PUBLIC_API_DOCS=true`, otherwise admin-only

## 10. Update Procedure

```bash
cd /opt/finvista
git pull

cd /opt/finvista/finvista-backend
./gradlew test bootJar
sudo systemctl restart finvista-backend

cd /opt/finvista/finvista-frontend
npm install
npm run build
sudo systemctl restart finvista-frontend
```

## 11. Rollback Procedure

1. Keep previous Git tag/commit known good.
2. Checkout previous release:

```bash
cd /opt/finvista
git checkout <previous-tag-or-commit>
```

3. Rebuild backend/frontend and restart services.
4. If DB migration caused issue, restore DB backup.

## 12. Notes for Database Choice

- VPS Postgres now is acceptable for early launch.
- Keep DB private (no public open port), backup daily, and test restore.
- For future migration, use:
  - [`DB_MIGRATION_VPS_TO_MANAGED.md`](./DB_MIGRATION_VPS_TO_MANAGED.md)
