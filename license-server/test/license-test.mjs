#!/usr/bin/env node
// End-to-end tests for the Kaleido license server (run against the deployed Worker).
//
// Usage:
//   LICENSE_ADMIN_SECRET=... node test/license-test.mjs [server-url]
// or put the settings in license-server/.dev.vars (LICENSE_SERVER, LICENSE_ADMIN_SECRET).
//
// Covers: valid activation, wrong key, tampered token, wrong install ID, third device,
// revoked key, admin reset, expired key, rate limit, admin auth, token signature.

import { readFileSync, existsSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { createPublicKey, verify as cryptoVerify } from "node:crypto";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..");

function loadDevVars() {
  const out = {};
  const file = join(root, ".dev.vars");
  if (existsSync(file)) {
    for (const line of readFileSync(file, "utf8").split(/\r?\n/)) {
      const m = /^([A-Z0-9_]+)=(.*)$/.exec(line.trim());
      if (m) out[m[1]] = m[2].replace(/^"|"$/g, "");
    }
  }
  return out;
}

function publicKeyFromToml() {
  const toml = readFileSync(join(root, "wrangler.toml"), "utf8");
  const m = /PUBLIC_KEY\s*=\s*"([^"]+)"/.exec(toml);
  return m ? m[1] : "";
}

const devVars = loadDevVars();
const SERVER = (process.argv[2] || process.env.LICENSE_SERVER || devVars.LICENSE_SERVER || "http://127.0.0.1:8787").replace(/\/+$/, "");
const SECRET = process.env.LICENSE_ADMIN_SECRET || devVars.LICENSE_ADMIN_SECRET || devVars.ADMIN_SECRET || "";
const PUB = process.env.PUBLIC_KEY || publicKeyFromToml();

let passed = 0;
let failed = 0;
const failures = [];

function check(name, cond, detail = "") {
  if (cond) {
    passed++;
    console.log(`  PASS  ${name}`);
  } else {
    failed++;
    failures.push(name);
    console.log(`  FAIL  ${name}${detail ? "  (" + detail + ")" : ""}`);
  }
}

async function post(path, body, headers = {}) {
  const res = await fetch(SERVER + path, {
    method: "POST",
    headers: { "content-type": "application/json", ...headers },
    body: JSON.stringify(body || {}),
  });
  let data = null;
  try {
    data = await res.json();
  } catch {
    /* ignore */
  }
  return { status: res.status, data };
}

async function admin(path, body) {
  return post(path, body, { "x-admin-secret": SECRET });
}

function adminPost(path, body) {
  return post(path, body, { "x-admin-secret": SECRET });
}

function b64urlDecode(s) {
  return Buffer.from(s.replace(/-/g, "+").replace(/_/g, "/"), "base64");
}

// Verifies a token with the Ed25519 public key: signature, shape, install ID, expiry.
function verifyToken(token, expectedInstallId, nowSec = Math.floor(Date.now() / 1000)) {
  if (typeof token !== "string") return { ok: false, why: "not a string" };
  const parts = token.split(".");
  if (parts.length !== 2) return { ok: false, why: "bad shape" };
  let payload;
  try {
    payload = JSON.parse(b64urlDecode(parts[0]).toString("utf8"));
  } catch {
    return { ok: false, why: "bad payload" };
  }
  let sigOk = false;
  try {
    sigOk = cryptoVerify(null, Buffer.from(parts[0]), createPublicKey({ key: Buffer.from(PUB, "base64"), format: "der", type: "spki" }), b64urlDecode(parts[1]));
  } catch (e) {
    return { ok: false, why: "key error: " + e.message };
  }
  if (!sigOk) return { ok: false, why: "bad signature" };
  if (payload.v !== 1) return { ok: false, why: "bad version" };
  if (payload.iid !== expectedInstallId) return { ok: false, why: "install id mismatch" };
  if (!(payload.exp > nowSec)) return { ok: false, why: "expired" };
  return { ok: true, payload };
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const installA = "test-install-aaaa-1111";
const installB = "test-install-bbbb-2222";
const installC = "test-install-cccc-3333";

console.log(`Server: ${SERVER}`);
console.log(`Public key: ${PUB.slice(0, 16)}... (${PUB.length} chars)`);

// ---------------------------------------------------------------- 1. health + admin auth
console.log("\n[1] health and admin authentication");
{
  const res = await fetch(SERVER + "/health");
  const data = await res.json().catch(() => null);
  check("health returns 200 ok", res.status === 200 && data?.ok === true, `status ${res.status}`);
  const none = await post("/admin/list", {});
  check("admin without secret is rejected (401)", none.status === 401 && none.data?.error === "unauthorized", `status ${none.status}`);
  const wrong = await post("/admin/list", {}, { "x-admin-secret": "not-the-secret" });
  check("admin with wrong secret is rejected (401)", wrong.status === 401, `status ${wrong.status}`);
  const get = await fetch(SERVER + "/admin/list");
  check("GET on admin is rejected (405)", get.status === 405, `status ${get.status}`);
}

// ---------------------------------------------------------------- 2. create key
console.log("\n[2] admin create");
let key30 = null;
let id30 = null;
{
  const r = await adminPost("/admin/create", { days: 30, note: "test-30d" });
  check("create returns 200", r.status === 200 && r.data?.ok === true, `status ${r.status} ${JSON.stringify(r.data)}`);
  key30 = r.data?.keys?.[0]?.key;
  id30 = r.data?.keys?.[0]?.id;
  check("key has KLD-XXXX-XXXX-XXXX-XXXX shape", /^KLD(-[0-9A-HJKMNP-TV-Z]{4}){4}$/.test(key30 || ""), String(key30));
  const ttl = r.data?.keys?.[0]?.expiresAt - Math.floor(Date.now() / 1000);
  check("30-day key expires in about 30 days", ttl > 29 * 86400 && ttl <= 30 * 86400 + 5, `ttl ${ttl}`);
}

// ---------------------------------------------------------------- 3. activate: wrong input
console.log("\n[3] activation rejects bad input");
{
  const wrongKey = await post("/activate", { key: "KLD-0000-0000-0000-0000", installId: installA });
  check("unknown key -> 404 invalid_key", wrongKey.status === 404 && wrongKey.data?.error === "invalid_key", `status ${wrongKey.status} ${wrongKey.data?.error}`);
  const badShape = await post("/activate", { key: "hello", installId: installA });
  check("malformed key -> 404 invalid_key", badShape.status === 404 && badShape.data?.error === "invalid_key", `status ${badShape.status}`);
  const badInstall = await post("/activate", { key: key30, installId: "x" });
  check("bad install ID -> 400 invalid_install_id", badInstall.status === 400 && badInstall.data?.error === "invalid_install_id", `status ${badInstall.status}`);
  const notJson = await fetch(SERVER + "/activate", { method: "POST", headers: { "content-type": "application/json" }, body: "not-json" });
  check("garbage body -> 400 invalid_request", notJson.status === 400, `status ${notJson.status}`);
  // Keys are case-insensitive and accept missing dashes.
  const loose = await post("/activate", { key: key30.replace(/-/g, " ").toLowerCase(), installId: installA });
  check("key accepted with spaces and lower case", loose.status === 200 && loose.data?.ok === true, `status ${loose.status}`);
}

// ---------------------------------------------------------------- 4. valid activation + validate
console.log("\n[4] valid activation and validation");
let tokenA = null;
{
  const r = await post("/activate", { key: key30, installId: installA });
  check("valid key activates", r.status === 200 && r.data?.ok === true, `status ${r.status} ${r.data?.error || ""}`);
  tokenA = r.data?.token;
  const v = verifyToken(tokenA, installA);
  check("token signature verifies with public key", v.ok, v.why);
  check("token is bound to install A", v.ok && v.payload.iid === installA);
  check("token expiry equals license expiry", v.ok && v.payload.exp === r.data?.expiresAt);
  const again = await post("/activate", { key: key30, installId: installA });
  check("same device activates again without using a slot", again.status === 200 && again.data?.devicesUsed === 1, `status ${again.status} devicesUsed ${again.data?.devicesUsed}`);

  const val = await post("/validate", { token: tokenA, installId: installA });
  check("validate returns 200 with a fresh token", val.status === 200 && val.data?.ok === true && verifyToken(val.data.token, installA).ok, `status ${val.status} ${val.data?.error || ""}`);
  if (val.data?.token) tokenA = val.data.token;
}

// ---------------------------------------------------------------- 5. tampered tokens
console.log("\n[5] tampered tokens");
{
  const [body, sig] = tokenA.split(".");
  const payload = JSON.parse(b64urlDecode(body).toString("utf8"));
  const longer = Buffer.from(JSON.stringify({ ...payload, exp: payload.exp + 86400 * 365 })).toString("base64url");
  const extended = await post("/validate", { token: longer + "." + sig, installId: installA });
  check("token with extended expiry is rejected", extended.status === 401 && extended.data?.error === "invalid_token", `status ${extended.status}`);
  const otherBody = Buffer.from(JSON.stringify({ ...payload, iid: installB })).toString("base64url");
  const swapped = await post("/validate", { token: otherBody + "." + sig, installId: installA });
  check("token with swapped install ID is rejected", swapped.status === 401, `status ${swapped.status}`);
  const flipped = tokenA.slice(0, -3) + (tokenA.endsWith("AAA") ? "BBB" : "AAA");
  const badSig = await post("/validate", { token: flipped, installId: installA });
  check("token with broken signature is rejected", badSig.status === 401, `status ${badSig.status}`);
  const wrongInstall = await post("/validate", { token: tokenA, installId: installB });
  check("valid token sent with another install ID is rejected", wrongInstall.status === 401, `status ${wrongInstall.status}`);
  const garbage = await post("/validate", { token: "abc", installId: installA });
  check("garbage token is rejected", garbage.status === 401, `status ${garbage.status}`);
  check("local verifier rejects the extended token too", !verifyToken(longer + "." + sig, installA).ok);
}

// ---------------------------------------------------------------- 6. 2-device limit
console.log("\n[6] device limit");
{
  const b = await post("/activate", { key: key30, installId: installB });
  check("second device activates", b.status === 200 && b.data?.devicesUsed === 2, `status ${b.status} ${b.data?.error || ""}`);
  const c = await post("/activate", { key: key30, installId: installC });
  check("third device gets 403 device_limit", c.status === 403 && c.data?.error === "device_limit", `status ${c.status} ${c.data?.error}`);
  const a2 = await post("/validate", { token: tokenA, installId: installA });
  check("first device keeps working", a2.status === 200, `status ${a2.status}`);
}

// ---------------------------------------------------------------- 7. revoke
console.log("\n[7] revoke");
{
  const rev = await adminPost("/admin/revoke", { key: key30 });
  check("revoke by key returns 200", rev.status === 200 && rev.data?.id === id30, `status ${rev.status}`);
  const val = await post("/validate", { token: tokenA, installId: installA });
  check("validate on revoked key -> 403 revoked", val.status === 403 && val.data?.error === "revoked", `status ${val.status} ${val.data?.error}`);
  const act = await post("/activate", { key: key30, installId: installA });
  check("activate on revoked key -> 403 revoked", act.status === 403 && act.data?.error === "revoked", `status ${act.status} ${act.data?.error}`);
  const list = await adminPost("/admin/list", {});
  const row = list.data?.licenses?.find((l) => l.id === id30);
  check("admin list shows the key revoked with 2 devices", row?.revoked === true && row?.devices?.length === 2, JSON.stringify(row));
  check("admin list hides the key body", typeof row?.key === "string" && row.key.includes("****"), row?.key);
  check("admin list has no plaintext key", !JSON.stringify(list.data).includes(key30.slice(4, 12)), "key leaked in list");
}

// ---------------------------------------------------------------- 8. reset devices
console.log("\n[8] admin reset");
{
  const created = await adminPost("/admin/create", { days: 7, note: "test-reset" });
  const key = created.data.keys[0].key;
  const id = created.data.keys[0].id;
  const a = await post("/activate", { key, installId: installA });
  const b = await post("/activate", { key, installId: installB });
  check("key activates two devices", a.status === 200 && b.status === 200);
  const blocked = await post("/activate", { key, installId: installC });
  check("third device blocked before reset", blocked.status === 403 && blocked.data?.error === "device_limit");
  const reset = await adminPost("/admin/reset", { id });
  check("reset removes 2 devices", reset.status === 200 && reset.data?.devicesRemoved === 2, JSON.stringify(reset.data));
  const stale = await post("/validate", { token: a.data.token, installId: installA });
  check("old token is refused after reset -> 403 device_reset", stale.status === 403 && stale.data?.error === "device_reset", `status ${stale.status} ${stale.data?.error}`);
  const c = await post("/activate", { key, installId: installC });
  check("third device can now activate", c.status === 200 && c.data?.devicesUsed === 1, `status ${c.status} ${c.data?.error || ""}`);
  const dump = await adminPost("/admin/list", {});
  check("list shows 1 device after reset", dump.data.licenses.find((l) => l.id === id)?.devices?.length === 1);
  await adminPost("/admin/revoke", { id });
}

// ---------------------------------------------------------------- 9. expiry
console.log("\n[9] expiry");
{
  const created = await adminPost("/admin/create", { ttlSeconds: 2, note: "test-expiry" });
  const key = created.data.keys[0].key;
  const act = await post("/activate", { key, installId: installA });
  check("short key activates before expiry", act.status === 200, `status ${act.status} ${act.data?.error || ""}`);
  await sleep(3200);
  const val = await post("/validate", { token: act.data.token, installId: installA });
  check("validate after expiry -> 403 expired", val.status === 403 && val.data?.error === "expired", `status ${val.status} ${val.data?.error}`);
  const act2 = await post("/activate", { key, installId: installA });
  check("activate after expiry -> 403 expired", act2.status === 403 && act2.data?.error === "expired", `status ${act2.status} ${act2.data?.error}`);
  const v = verifyToken(act.data.token, installA);
  check("expired token is refused by the client check", !v.ok, v.why);
  const created0 = await adminPost("/admin/create", { days: 0 });
  check("create with 0 days is rejected", created0.status === 400, `status ${created0.status}`);
  const createdBad = await adminPost("/admin/create", { days: 99999 });
  check("create with too many days is rejected", createdBad.status === 400, `status ${createdBad.status}`);
}

// ---------------------------------------------------------------- 10. batch create + list
console.log("\n[10] batch create");
{
  const created = await adminPost("/admin/create", { days: 30, count: 3, note: "test-batch" });
  check("batch create returns 3 distinct keys", created.status === 200 && created.data?.keys?.length === 3 && new Set(created.data.keys.map((k) => k.key)).size === 3);
  for (const k of created.data.keys) await adminPost("/admin/revoke", { id: k.id });
}

// ---------------------------------------------------------------- 11. rate limiting (last: it blocks this IP on /activate for a minute)
console.log("\n[11] rate limiting");
{
  let limited = null;
  for (let i = 0; i < 40; i++) {
    const r = await post("/activate", { key: "KLD-0000-0000-0000-0000", installId: installA });
    if (r.status === 429) {
      limited = r;
      break;
    }
  }
  check("activate is rate limited (429 rate_limited)", limited?.data?.error === "rate_limited", limited ? `status ${limited.status}` : "never limited in 40 tries");
}

console.log(`\n${passed} passed, ${failed} failed`);
if (failed) {
  console.log("Failed: " + failures.join("; "));
  process.exit(1);
}
