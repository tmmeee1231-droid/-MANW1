# Deployment

The backend and Telegram bot are separate Node.js services. PostgreSQL stores pairing codes and device metadata.

## API service
Root directory: `server`
Required variables:
- `DATABASE_URL` — attach a PostgreSQL database.
- `ADMIN_API_KEY` — generate a long random secret and set it only in the API and bot service variables.
- `PORT` — supplied by the platform.

## Telegram bot service
Root directory: `bot`
Required variables:
- `TELEGRAM_BOT_TOKEN` — from BotFather; keep secret.
- `TELEGRAM_ALLOWED_USER_IDS` — comma-separated numeric Telegram user IDs allowed to use the bot.
- `MANW_API_URL` — HTTPS public URL of the API.
- `ADMIN_API_KEY` — same server-side admin secret.

## Deployment safety
Provisioning cloud services or databases may incur charges. Review the platform's current plan and pricing before deploying. Never commit secrets. Do not put the admin key in the Android APK or public dashboard.

## Current scope
Pairing, heartbeat, device listing and revocation only. Media transfer, notification forwarding and destructive actions are not implemented.
