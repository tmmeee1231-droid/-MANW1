import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import crypto from "node:crypto";
import { DatabaseSync } from "node:sqlite";

const app = express();
app.disable("x-powered-by");
app.use(helmet());
app.use(express.json({ limit: "16kb" }));

const pairingLimiter = rateLimit({ windowMs: 15 * 60 * 1000, limit: 10, standardHeaders: "draft-7", legacyHeaders: false });
const adminLimiter = rateLimit({ windowMs: 15 * 60 * 1000, limit: 30, standardHeaders: "draft-7", legacyHeaders: false });
const PORT = Number(process.env.PORT || 3000);
const ADMIN_API_KEY = process.env.ADMIN_API_KEY;
const DB_PATH = process.env.DB_PATH || "./data/manw.sqlite";

if (!ADMIN_API_KEY || ADMIN_API_KEY.length < 32) {
  console.error("Set ADMIN_API_KEY to a private random value of at least 32 characters.");
  process.exit(1);
}

import { mkdirSync } from "node:fs";
import { dirname } from "node:path";
if (DB_PATH !== ":memory:") mkdirSync(dirname(DB_PATH), { recursive: true });
const db = new DatabaseSync(DB_PATH);
db.exec("PRAGMA journal_mode = WAL; PRAGMA foreign_keys = ON;");
db.exec(`
  CREATE TABLE IF NOT EXISTS pairing_codes (
    code_hash TEXT PRIMARY KEY,
    expires_at INTEGER NOT NULL,
    used_at INTEGER
  );
  CREATE TABLE IF NOT EXISTS devices (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    token_hash TEXT NOT NULL UNIQUE,
    created_at INTEGER NOT NULL,
    last_seen_at INTEGER,
    revoked_at INTEGER
  );
  CREATE INDEX IF NOT EXISTS devices_last_seen_idx ON devices(last_seen_at);
`);

const sha256 = value => crypto.createHash("sha256").update(value).digest("hex");
const randomToken = () => crypto.randomBytes(32).toString("base64url");
const randomCode = () => String(crypto.randomInt(100000, 1000000));
const adminOnly = (req, res, next) => {
  const supplied = req.get("authorization") || "";
  const expected = `Bearer ${ADMIN_API_KEY}`;
  const a = Buffer.from(supplied);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return res.status(401).json({ error: "unauthorized" });
  next();
};
const iso = value => value ? new Date(value).toISOString() : null;

app.get("/health", (_req, res) => res.json({ ok: true, service: "manw-shadow-control-api", storage: "sqlite" }));

app.post("/v1/pairing-codes", adminLimiter, adminOnly, (_req, res) => {
  const code = randomCode();
  db.prepare("INSERT INTO pairing_codes(code_hash, expires_at) VALUES(?, ?)").run(sha256(code), Date.now() + 5 * 60 * 1000);
  res.status(201).json({ code, expiresInSeconds: 300 });
});

app.post("/v1/pair", pairingLimiter, (req, res) => {
  const code = String(req.body?.code || "").trim();
  const name = String(req.body?.deviceName || "").trim().slice(0, 80);
  if (!/^\d{6}$/.test(code) || !name) return res.status(400).json({ error: "valid_code_and_device_name_required" });

  const codeHash = sha256(code);
  const found = db.prepare("SELECT code_hash FROM pairing_codes WHERE code_hash=? AND used_at IS NULL AND expires_at>?").get(codeHash, Date.now());
  if (!found) return res.status(400).json({ error: "invalid_or_expired_code" });

  const id = crypto.randomUUID();
  const deviceToken = randomToken();
  const now = Date.now();
  const pairTransaction = db.transaction(() => {
    const stillValid = db.prepare("SELECT code_hash FROM pairing_codes WHERE code_hash=? AND used_at IS NULL AND expires_at>?").get(codeHash, Date.now());
    if (!stillValid) throw new Error("pairing_code_already_used");
    db.prepare("INSERT INTO devices(id,name,token_hash,created_at,last_seen_at) VALUES(?,?,?,?,?)")
      .run(id, name, sha256(deviceToken), now, now);
    db.prepare("UPDATE pairing_codes SET used_at=? WHERE code_hash=?").run(now, codeHash);
  });
  try {
    pairTransaction();
    res.status(201).json({ deviceId: id, deviceToken, message: "Store this token securely; it is shown once." });
  } catch (error) {
    if (error.message === "pairing_code_already_used") return res.status(400).json({ error: "invalid_or_expired_code" });
    console.error("pairing failed", error);
    res.status(500).json({ error: "pairing_failed" });
  }
});

app.post("/v1/device/heartbeat", (req, res) => {
  const token = (req.get("authorization") || "").replace(/^Bearer\s+/i, "");
  if (!/^[A-Za-z0-9_-]{40,60}$/.test(token)) return res.status(401).json({ error: "unauthorized" });
  const result = db.prepare("UPDATE devices SET last_seen_at=? WHERE token_hash=? AND revoked_at IS NULL").run(Date.now(), sha256(token));
  if (!result.changes) return res.status(401).json({ error: "unauthorized" });
  const device = db.prepare("SELECT id FROM devices WHERE token_hash=?").get(sha256(token));
  res.json({ ok: true, deviceId: device.id, serverTime: new Date().toISOString() });
});

app.get("/v1/devices", adminLimiter, adminOnly, (_req, res) => {
  const rows = db.prepare("SELECT id,name,created_at,last_seen_at,revoked_at FROM devices ORDER BY created_at DESC LIMIT 100").all();
  res.json({ devices: rows.map(d => ({
    id: d.id, name: d.name, created_at: iso(d.created_at),
    last_seen_at: iso(d.last_seen_at), revoked_at: iso(d.revoked_at)
  })) });
});

app.post("/v1/devices/:id/revoke", adminLimiter, adminOnly, (req, res) => {
  const result = db.prepare("UPDATE devices SET revoked_at=? WHERE id=? AND revoked_at IS NULL").run(Date.now(), req.params.id);
  if (!result.changes) return res.status(404).json({ error: "device_not_found_or_already_revoked" });
  res.json({ ok: true, deviceId: req.params.id });
});

app.use((error, _req, res, _next) => {
  console.error("request error", error);
  res.status(500).json({ error: "internal_error" });
});

const server = app.listen(PORT, "127.0.0.1", () => console.log(`MANW API listening on 127.0.0.1:${PORT}; SQLite: ${DB_PATH}`));
const shutdown = () => {
  server.close(() => {
    try { db.close(); } catch {}
    process.exit(0);
  });
};
process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
