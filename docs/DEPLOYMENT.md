# Deployment — zero-cost test setup

This project has three parts: the API, PostgreSQL database, and Telegram bot. The Android APK is built by GitHub Actions.

## Suggested free setup for testing

### 1. PostgreSQL database: Neon Free
- Create a Neon Free project and copy its PostgreSQL connection string.
- The current Free plan advertises 1 GB storage and 100 compute-hours per project each month.
- Compute scales to zero while idle; the first connection may take a moment to wake it.
- Keep an eye on the usage dashboard. Do not select a paid plan or enable paid add-ons.

### 2. API: Render Free Web Service
- Create a Web Service from this GitHub repository.
- Set its root directory to `server`.
- Build command: `npm install`
- Start command: `npm start`
- Health check path: `/health`
- Add environment variables:
  - `DATABASE_URL`: Neon connection string.
  - `ADMIN_API_KEY`: a long random secret generated privately.
  - `PGSSLMODE`: leave unset for Neon.
- Choose the Free instance explicitly.
- Render Free web services sleep after 15 minutes without inbound traffic and can take about a minute to wake. Their local filesystem is temporary, so keep database data in Neon.
- Do not attach paid disks or upgrade the service. If no payment method is on file, Render says included-usage exhaustion suspends services rather than charging for overages.

### 3. Telegram bot: run locally in Termux
To avoid paying for a separate always-on background worker, run the bot on one of your own Android phones using Termux:
- Install Node.js 20 or newer in Termux.
- Clone this repository, then run `npm install` inside `bot`.
- Create a private `.env` file using `.env.example`.
- Set `TELEGRAM_BOT_TOKEN`, `TELEGRAM_ALLOWED_USER_IDS`, `MANW_API_URL`, and `ADMIN_API_KEY`.
- Run `npm start` and keep Termux running with network access.
- The bot will be unavailable when that phone is off, disconnected, or Termux is stopped.

## Important cost and reliability notes
- These are free-tier testing resources, not a production uptime guarantee. Provider limits and terms can change.
- Never enable a paid plan, paid add-on, or billing upgrade. If a setup screen asks for a payment method or shows a paid amount, stop and review it before continuing.
- Render's own free PostgreSQL database is intentionally not used here because free Render Postgres databases expire after 30 days.
- No cloud resources are created by this repository. You must create provider accounts and services yourself, and review each screen before confirming.

## Secrets
Never commit `.env`, `TELEGRAM_BOT_TOKEN`, `ADMIN_API_KEY`, or database connection strings. Keep the admin key only in the API host and the private Termux bot environment. Never place it in the Android app or public dashboard.

## Current scope
Pairing, heartbeat, device listing, and revocation only. Media transfer, notification forwarding, camera/microphone access, remote deletion, and factory reset are not implemented.
