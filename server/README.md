# MANW Shadow Control API

Node.js API for explicit device pairing and device presence only.

## Required environment
- `DATABASE_URL`: PostgreSQL connection string.
- `ADMIN_API_KEY`: long random secret; never commit it.
- `PORT`: supplied by the host (defaults to 3000).
- `PGSSLMODE=disable` only for a trusted local PostgreSQL instance.

## Run
```bash
cd server
npm install
npm start
``

## Routes
- `GET /health`: health check.
- `POST /v1/pairing-codes`: admin bearer token; creates a one-use six-digit code valid for five minutes.
- `POST /v1/pair`: body `{"code":"123456","deviceName":"My phone"}`; consumes the code and returns a device ID and one-time device token.
- `POST /v1/device/heartbeat`: device bearer token; updates last-seen time.
- `GET /v1/devices`: admin bearer token; lists device metadata.
- `POST /v1/devices/:id/revoke`: admin bearer token; revokes a device token.

## Security notes
- Tokens are stored as SHA-256 hashes; device tokens are returned once.
- Pairing codes expire after five minutes and can only be used once.
- Use HTTPS in production.
- Restrict access to the admin API key and rotate it if exposed.
- This API does not access media, notifications, microphone, camera, or device controls.
- Do not expose `ADMIN_API_KEY` in the Android app or browser dashboard. The Telegram bot must authenticate server-side and enforce an explicit Telegram user allowlist before calling admin routes.
