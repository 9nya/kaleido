// Kaleido license server. Cloudflare Worker + D1 (binding DB).
//
// Secrets (set with `wrangler secret put`, never in Git):
//   SIGNING_KEY  Ed25519 private key, PKCS#8 DER, base64 (single line)
//   ADMIN_SECRET random hex string used by admin.js
// Vars:
//   PUBLIC_KEY   Ed25519 public key, SPKI DER, base64 (same value is shipped in the mod)
//
// Endpoints (all POST, JSON body):
//   /activate        { key, installId }        -> { token, expiresAt }
//   /validate        { token, installId }      -> { token, expiresAt }
//   /admin/create    { days?, ttlSeconds?, count?, note? }
//   /admin/list      {}
//   /admin/revoke    { id } | { key }
//   /admin/reset     { id } | { key }
//   GET /health

const MAX_DEVICES = 2;
const MAX_BODY_BYTES = 4096;
const KEY_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"; // Crockford base32 (no I, L, O, U)
const RATE_LIMITS = { activate: 20, validate: 60, admin: 120 }; // requests per minute per IP and route

const enc = new TextEncoder();
const dec = new TextDecoder();

function json(status, body) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "referrer-policy": "no-referrer",
    },
  });
}

function fail(status, error) {
  return json(status, { ok: false, error });
}

function nowSec() {
  return Math.floor(Date.now() / 1000);
}

// ---------------------------------------------------------------- encoding helpers

function b64url(bytes) {
  let bin = "";
  for (const b of bytes) bin += String.fromCharCode(b);
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function b64decode(s) {
  const bin = atob(s);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function b64urlDecode(s) {
  const pad = s.length % 4 === 0 ? "" : "=".repeat(4 - (s.length % 4));
  return b64decode(s.replace(/-/g, "+").replace(/_/g, "/") + pad);
}

function hex(bytes) {
  return [...bytes].map((b) => b.toString(16).padStart(2, "0")).join("");
}

async function sha256hex(text) {
  return hex(new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(text))));
}

function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  const ab = enc.encode(a);
  const bb = enc.encode(b);
  let diff = ab.length ^ bb.length;
  const len = Math.max(ab.length, bb.length);
  for (let i = 0; i < len; i++) diff |= (ab[i] || 0) ^ (bb[i] || 0);
  return diff === 0;
}

// ---------------------------------------------------------------- keys

// Accepts KLD-XXXX-XXXX-XXXX-XXXX (dashes and spaces optional, case-insensitive).
// Returns the canonical 16-char body or null.
function normalizeKey(input) {
  if (typeof input !== "string") return null;
  let s = input.toUpperCase().replace(/[^0-9A-Z]/g, "");
  if (s.length === 19 && s.startsWith("KLD")) s = s.slice(3);
  s = s.replace(/O/g, "0").replace(/[IL]/g, "1");
  if (s.length !== 16) return null;
  for (const c of s) if (!KEY_ALPHABET.includes(c)) return null;
  return s;
}

function formatKey(body) {
  return "KLD-" + body.slice(0, 4) + "-" + body.slice(4, 8) + "-" + body.slice(8, 12) + "-" + body.slice(12, 16);
}

function randomKey() {
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  let body = "";
  for (const b of bytes) body += KEY_ALPHABET[b & 31]; // 32 symbols: no modulo bias
  return formatKey(body);
}

// ---------------------------------------------------------------- Ed25519 tokens

// Token format: base64url(payload JSON) "." base64url(64-byte signature).
// Payload: { v: 1, lid: <license id>, iid: <install id>, iat: <unix>, exp: <unix> }
let cachedSignKey = null;
let cachedVerifyKey = null;

async function signingKey(env) {
  if (!cachedSignKey) {
    const raw = b64decode(env.SIGNING_KEY.trim());
    cachedSignKey = await crypto.subtle.importKey("pkcs8", raw, { name: "Ed25519" }, false, ["sign"]);
  }
  return cachedSignKey;
}

async function verifyKey(env) {
  if (!cachedVerifyKey) {
    const raw = b64decode(env.PUBLIC_KEY.trim());
    cachedVerifyKey = await crypto.subtle.importKey("spki", raw, { name: "Ed25519" }, false, ["verify"]);
  }
  return cachedVerifyKey;
}

async function signToken(env, payload) {
  const body = b64url(enc.encode(JSON.stringify(payload)));
  const sig = await crypto.subtle.sign({ name: "Ed25519" }, await signingKey(env), enc.encode(body));
  return body + "." + b64url(new Uint8Array(sig));
}

async function verifyToken(env, token) {
  if (typeof token !== "string" || token.length > 2048) return null;
  const parts = token.split(".");
  if (parts.length !== 2) return null;
  try {
    const ok = await crypto.subtle.verify(
      { name: "Ed25519" },
      await verifyKey(env),
      b64urlDecode(parts[1]),
      enc.encode(parts[0]),
    );
    if (!ok) return null;
    const payload = JSON.parse(dec.decode(b64urlDecode(parts[0])));
    if (!payload || payload.v !== 1) return null;
    if (!Number.isInteger(payload.lid) || typeof payload.iid !== "string") return null;
    if (!Number.isInteger(payload.exp) || !Number.isInteger(payload.iat)) return null;
    return payload;
  } catch {
    return null;
  }
}

// ---------------------------------------------------------------- request helpers

async function readJson(request) {
  const len = Number(request.headers.get("content-length") || 0);
  if (len > MAX_BODY_BYTES) return null;
  const text = await request.text();
  if (text.length > MAX_BODY_BYTES) return null;
  try {
    const v = JSON.parse(text);
    return v && typeof v === "object" && !Array.isArray(v) ? v : null;
  } catch {
    return null;
  }
}

function clientIp(request) {
  return request.headers.get("cf-connecting-ip") || "127.0.0.1";
}

// Fixed-window per-minute limiter stored in D1. Returns true when the request is allowed.
async function allow(env, request, route) {
  const limit = RATE_LIMITS[route] || 30;
  const windowStart = Math.floor(nowSec() / 60) * 60;
  const bucket = route + ":" + clientIp(request) + ":" + windowStart;
  try {
    const row = await env.DB.prepare("SELECT count FROM rate_limits WHERE bucket = ?").bind(bucket).first();
    if (row) {
      const count = row.count + 1;
      if (count > limit) return false;
      await env.DB.prepare("UPDATE rate_limits SET count = ? WHERE bucket = ?").bind(count, bucket).run();
    } else {
      await env.DB.prepare("INSERT INTO rate_limits (bucket, window_start, count) VALUES (?, ?, 1)").bind(bucket, windowStart).run();
      // Occasional cleanup of old windows.
      if (Math.random() < 0.02) {
        await env.DB.prepare("DELETE FROM rate_limits WHERE window_start < ?").bind(windowStart - 3600).run();
      }
    }
    return true;
  } catch {
    return true; // limiter must never take the service down
  }
}

function validInstallId(v) {
  return typeof v === "string" && /^[A-Za-z0-9_-]{8,128}$/.test(v);
}

async function findLicense(env, body) {
  if (body.id !== undefined) {
    const id = Number(body.id);
    if (!Number.isInteger(id) || id <= 0) return { error: "bad_id" };
    const row = await env.DB.prepare("SELECT * FROM licenses WHERE id = ?").bind(id).first();
    return row ? { row } : { error: "not_found" };
  }
  if (typeof body.key === "string") {
    const norm = normalizeKey(body.key);
    if (!norm) return { error: "bad_key" };
    const row = await env.DB.prepare("SELECT * FROM licenses WHERE key_hash = ?").bind(await sha256hex(norm)).first();
    return row ? { row } : { error: "not_found" };
  }
  return { error: "missing_id" };
}

// ---------------------------------------------------------------- public endpoints

async function activate(env, request) {
  if (!(await allow(env, request, "activate"))) return fail(429, "rate_limited");
  const body = await readJson(request);
  if (!body) return fail(400, "invalid_request");
  if (!validInstallId(body.installId)) return fail(400, "invalid_install_id");
  const norm = normalizeKey(body.key);
  if (!norm) return fail(404, "invalid_key");

  const keyHash = await sha256hex(norm);
  const lic = await env.DB.prepare("SELECT * FROM licenses WHERE key_hash = ?").bind(keyHash).first();
  if (!lic) return fail(404, "invalid_key");
  const now = nowSec();
  if (lic.revoked) return fail(403, "revoked");
  if (lic.expires_at <= now) return fail(403, "expired");

  const existing = await env.DB.prepare("SELECT install_id FROM devices WHERE license_id = ?").bind(lic.id).all();
  const devices = existing.results || [];
  const bound = devices.some((d) => d.install_id === body.installId);
  if (!bound && devices.length >= MAX_DEVICES) return fail(403, "device_limit");
  if (bound) {
    await env.DB.prepare("UPDATE devices SET last_seen = ? WHERE license_id = ? AND install_id = ?").bind(now, lic.id, body.installId).run();
  } else {
    await env.DB.prepare("INSERT INTO devices (license_id, install_id, first_seen, last_seen) VALUES (?, ?, ?, ?)").bind(lic.id, body.installId, now, now).run();
  }

  const token = await signToken(env, { v: 1, lid: lic.id, iid: body.installId, iat: now, exp: lic.expires_at });
  return json(200, { ok: true, token, expiresAt: lic.expires_at, devicesUsed: devices.length + (bound ? 0 : 1), devicesMax: MAX_DEVICES });
}

async function validate(env, request) {
  if (!(await allow(env, request, "validate"))) return fail(429, "rate_limited");
  const body = await readJson(request);
  if (!body) return fail(400, "invalid_request");
  if (!validInstallId(body.installId)) return fail(400, "invalid_install_id");

  const payload = await verifyToken(env, body.token);
  if (!payload) return fail(401, "invalid_token");
  if (payload.iid !== body.installId) return fail(401, "invalid_token");

  const lic = await env.DB.prepare("SELECT * FROM licenses WHERE id = ?").bind(payload.lid).first();
  if (!lic) return fail(401, "invalid_token");
  const now = nowSec();
  if (lic.revoked) return fail(403, "revoked");
  if (lic.expires_at <= now) return fail(403, "expired");

  const device = await env.DB.prepare("SELECT install_id FROM devices WHERE license_id = ? AND install_id = ?").bind(lic.id, body.installId).first();
  if (!device) return fail(403, "device_reset");
  await env.DB.prepare("UPDATE devices SET last_seen = ? WHERE license_id = ? AND install_id = ?").bind(now, lic.id, body.installId).run();

  const token = await signToken(env, { v: 1, lid: lic.id, iid: body.installId, iat: now, exp: lic.expires_at });
  return json(200, { ok: true, token, expiresAt: lic.expires_at });
}

// ---------------------------------------------------------------- admin endpoints

async function adminAuth(env, request) {
  const provided = request.headers.get("x-admin-secret") || "";
  return Boolean(env.ADMIN_SECRET) && safeEqual(provided, env.ADMIN_SECRET);
}

async function adminCreate(env, body) {
  const count = Math.min(Math.max(Number.isInteger(body.count) ? body.count : 1, 1), 50);
  let ttl;
  if (Number.isFinite(body.ttlSeconds)) {
    ttl = Math.max(1, Math.floor(body.ttlSeconds)); // used by the test suite
  } else {
    const days = Number.isFinite(body.days) ? Math.floor(body.days) : 30;
    if (days < 1 || days > 3650) return { status: 400, body: { ok: false, error: "bad_days" } };
    ttl = days * 86400;
  }
  const now = nowSec();
  const note = typeof body.note === "string" ? body.note.slice(0, 200) : null;
  const keys = [];
  for (let i = 0; i < count; i++) {
    const key = randomKey();
    const norm = normalizeKey(key);
    const hash = await sha256hex(norm);
    const res = await env.DB.prepare(
      "INSERT INTO licenses (key_hash, key_hint, created_at, expires_at, revoked, note) VALUES (?, ?, ?, ?, 0, ?)",
    ).bind(hash, norm.slice(-4), now, now + ttl, note).run();
    keys.push({ id: res.meta.last_row_id, key, expiresAt: now + ttl });
  }
  return { status: 200, body: { ok: true, keys } };
}

async function adminList(env) {
  const now = nowSec();
  const lics = (await env.DB.prepare("SELECT id, key_hint, created_at, expires_at, revoked, revoked_at, note FROM licenses ORDER BY id").all()).results || [];
  const devs = (await env.DB.prepare("SELECT license_id, install_id, first_seen, last_seen FROM devices ORDER BY first_seen").all()).results || [];
  const byLicense = new Map();
  for (const d of devs) {
    if (!byLicense.has(d.license_id)) byLicense.set(d.license_id, []);
    byLicense.get(d.license_id).push({
      installId: d.install_id.slice(0, 8) + "...",
      firstSeen: d.first_seen,
      lastSeen: d.last_seen,
    });
  }
  const licenses = lics.map((l) => ({
    id: l.id,
    key: "KLD-****-****-****-" + l.key_hint,
    createdAt: l.created_at,
    expiresAt: l.expires_at,
    expired: l.expires_at <= now,
    revoked: Boolean(l.revoked),
    revokedAt: l.revoked_at,
    note: l.note,
    devices: byLicense.get(l.id) || [],
  }));
  return { status: 200, body: { ok: true, now, licenses } };
}

async function adminRevoke(env, body) {
  const found = await findLicense(env, body);
  if (found.error) return { status: 404, body: { ok: false, error: "not_found" } };
  const now = nowSec();
  await env.DB.prepare("UPDATE licenses SET revoked = 1, revoked_at = COALESCE(revoked_at, ?) WHERE id = ?").bind(now, found.row.id).run();
  return { status: 200, body: { ok: true, id: found.row.id, revoked: true } };
}

async function adminReset(env, body) {
  const found = await findLicense(env, body);
  if (found.error) return { status: 404, body: { ok: false, error: "not_found" } };
  const res = await env.DB.prepare("DELETE FROM devices WHERE license_id = ?").bind(found.row.id).run();
  return { status: 200, body: { ok: true, id: found.row.id, devicesRemoved: res.meta.changes } };
}

// ---------------------------------------------------------------- router

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    if (request.method === "GET" && path === "/health") return json(200, { ok: true, service: "kaleido-license" });
    if (request.method !== "POST") return fail(405, "method_not_allowed");

    try {
      if (path === "/activate") return await activate(env, request);
      if (path === "/validate") return await validate(env, request);

      if (path.startsWith("/admin/")) {
        if (!(await allow(env, request, "admin"))) return fail(429, "rate_limited");
        if (!(await adminAuth(env, request))) return fail(401, "unauthorized");
        const body = (await readJson(request)) || {};
        switch (path) {
          case "/admin/create": {
            const r = await adminCreate(env, body);
            return json(r.status, r.body);
          }
          case "/admin/list": {
            const r = await adminList(env);
            return json(r.status, r.body);
          }
          case "/admin/revoke": {
            const r = await adminRevoke(env, body);
            return json(r.status, r.body);
          }
          case "/admin/reset": {
            const r = await adminReset(env, body);
            return json(r.status, r.body);
          }
          default:
            return fail(404, "not_found");
        }
      }
      return fail(404, "not_found");
    } catch (e) {
      // Never log request bodies or secrets.
      console.error("license server error:", e && e.message ? e.message : "unknown");
      return fail(500, "server_error");
    }
  },
};
