import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import crypto from "node:crypto";
import pg from "pg";

const { Pool } = pg;
const app = express();
app.disable("x-powered-by");
app.use(helmet());
app.use(express.json({ limit: "16kb" }));
const pairingLimiter = rateLimit({ windowMs: 15 * 60 * 1000, limit: 10, standardHeaders: "draft-7", legacyHeaders: false });
const adminLimiter = rateLimit({ windowMs: 15 * 60 * 1000, limit: 30, standardHeaders: "draft-7", legacyHeaders: false });

const PORT = Number(process.env.PORT || 3000);
const DATABASE_URL = process.env.DATABASE_URL;
const ADMIN_API_KEY = process.env.ADMIN_API_KEY;
const pool = DATABASE_URL ? new Pool({
  connectionString: DATABASE_URL,
  ssl: process.env.PGSSLMODE === "disable" ? false : { rejectUnauthorized: false }
}) : null;

if (!DATABASE_URL || !ADMIN_API_KEY) {
  console.error("Missing required DATABASE_URL or ADMIN_API_KEY");
  process.exit(1);
}

const sha256 = value => crypto.createHash("sha256").update(value).digest("hex");
const randomToken = () => crypto.randomBytes(32).toString("base64url");
const randomCode = () => String(crypto.randomInt(100000, 1000000));
const adminOnly = (req, res, next) => {
  const supplied = req.get("authorization") || "";
  const expected = `Bearer ${ADMIN_API_KEY}`;
  const a = Buffer.from(supplied);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
    return res.status(401).json({ error: "unauthorized" });
  }
  next();
};

const schema = `
CREATE TABLE IF NOT EXISTS pairing_codes (
  code_hash TEXT PRIMARY KEY,
  expires_at TIMESTAMPTZ NOT NULL,
  used_at TIMESTAMPTZ
);
CREATE TABLE IF NOT EXISTS devices (
  id UUID PRIMARY KEY,
  name TEXT NOT NULL,
  token_hash TEXT NOT NULL UNIQUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_seen_at TIMESTAMPTZ,
  revoked_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS devices_last_seen_idx ON devices(last_seen_at);
`;

await pool.query(schema);

app.get("/health", (_req, res) => res.json({ ok: true, service: "manw-shadow-control-api" }));

app.post("/v1/pairing-codes", adminLimiter, adminOnly, async (_req, res) => {
  const code = randomCode();
  await pool.query(
    "INSERT INTO pairing_codes(code_hash, expires_at) VALUES($1, NOW() + INTERVAL '5 minutes')",
    [sha256(code)]
  );
  res.status(201).json({ code, expiresInSeconds: 300 });
});

app.post("/v1/pair", pairingLimiter, async (req, res) => {
  const code = String(req.body?.code || "").trim();
  const name = String(req.body?.deviceName || "").trim().slice(0, 80);
  if (!/^\d{6}$/.test(code) || !name) {
    return res.status(400).json({ error: "valid_code_and_device_name_required" });
  }
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const found = await client.query(
      "SELECT code_hash FROM pairing_codes WHERE code_hash=$1 AND used_at IS NULL AND expires_at > NOW() FOR UPDATE",
      [sha256(code)]
    );
    if (!found.rowCount) {
      await client.query("ROLLBACK");
      return res.status(400).json({ error: "invalid_or_expired_code" });
    }
    const id = crypto.randomUUID();
    const deviceToken = randomToken();
    await client.query(
      "INSERT INTO devices(id,name,token_hash,last_seen_at) VALUES($1,$2,$3,NOW())",
      [id, name, sha256(deviceToken)]
    );
    await client.query("UPDATE pairing_codes SET used_at=NOW() WHERE code_hash=$1", [sha256(code)]);
    await client.query("COMMIT");
    res.status(201).json({ deviceId: id, deviceToken, message: "Store this token securely; it is shown once." });
  } catch (error) {
    await client.query("ROLLBACK");
    console.error("pairing failed", error);
    res.status(500).json({ error: "pairing_failed" });
  } finally {
    client.release();
  }
});

app.post("/v1/device/heartbeat", async (req, res) => {
  const token = (req.get("authorization") || "").replace(/^Bearer\s+/i, "");
  if (!/^[A-Za-z0-9_-]{40,60}$/.test(token)) return res.status(401).json({ error: "unauthorized" });
  const result = await pool.query(
    "UPDATE devices SET last_seen_at=NOW() WHERE token_hash=$1 AND revoked_at IS NULL RETURNING id",
    [sha256(token)]
  );
  if (!result.rowCount) return res.status(401).json({ error: "unauthorized" });
  res.json({ ok: true, deviceId: result.rows[0].id, serverTime: new Date().toISOString() });
});

app.get("/v1/devices", adminLimiter, adminOnly, async (_req, res) => {
  const result = await pool.query(
    "SELECT id,name,created_at,last_seen_at,revoked_at FROM devices ORDER BY created_at DESC LIMIT 100"
  );
  res.json({ devices: result.rows });
});

app.post("/v1/devices/:id/revoke", adminLimiter, adminOnly, async (req, res) => {
  const result = await pool.query(
    "UPDATE devices SET revoked_at=NOW() WHERE id=$1 AND revoked_at IS NULL RETURNING id",
    [req.params.id]
  );
  if (!result.rowCount) return res.status(404).json({ error: "device_not_found_or_already_revoked" });
  res.json({ ok: true, deviceId: result.rows[0].id });
});

app.use((error, _req, res, _next) => {
  console.error("request error", error);
  res.status(500).json({ error: "internal_error" });
});

app.listen(PORT, "0.0.0.0", () => console.log(`MANW API listening on ${PORT}`));
