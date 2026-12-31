#!/usr/bin/env node
// Produces token test vectors for the mod-side verifier (TokenCheck.java) from the live server.
// Usage: node test/make-token-vectors.mjs <out.json>
// Uses LICENSE_SERVER / LICENSE_ADMIN_SECRET from the environment or .dev.vars.
// The keys created here are revoked at the end.

import { readFileSync, writeFileSync, existsSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..");
const out = process.argv[2];
if (!out) {
  console.error("Usage: node test/make-token-vectors.mjs <out.json>");
  process.exit(2);
}

function loadDevVars() {
  const res = {};
  const file = join(root, ".dev.vars");
  if (!existsSync(file)) return res;
  for (const line of readFileSync(file, "utf8").split(/\r?\n/)) {
    const m = /^([A-Z0-9_]+)=(.*)$/.exec(line.trim());
    if (m) res[m[1]] = m[2].replace(/^"|"$/g, "");
  }
  return res;
}
const devVars = loadDevVars();
const SERVER = (process.env.LICENSE_SERVER || devVars.LICENSE_SERVER).replace(/\/+$/, "");
const SECRET = process.env.LICENSE_ADMIN_SECRET || devVars.LICENSE_ADMIN_SECRET || devVars.ADMIN_SECRET;

async function post(path, body, admin = false) {
  const res = await fetch(SERVER + path, {
    method: "POST",
    headers: { "content-type": "application/json", ...(admin ? { "x-admin-secret": SECRET } : {}) },
    body: JSON.stringify(body),
  });
  return { status: res.status, data: await res.json().catch(() => null) };
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const installA = "modtest-install-aaaa-1111";
const installB = "modtest-install-bbbb-2222";
const createdIds = [];
const vectors = [];

const k1 = await post("/admin/create", { days: 30, note: "token vector test" }, true);
createdIds.push(k1.data.keys[0].id);
const act = await post("/activate", { key: k1.data.keys[0].key, installId: installA });
if (act.status !== 200) throw new Error("activate failed: " + JSON.stringify(act));
const good = act.data.token;
const [body, sig] = good.split(".");
const payload = JSON.parse(Buffer.from(body, "base64url").toString("utf8"));

vectors.push({ name: "valid token for install A", token: good, installId: installA, expect: "OK" });
vectors.push({ name: "valid token with another install ID", token: good, installId: installB, expect: "WRONG_INSTALL" });
const extended = Buffer.from(JSON.stringify({ ...payload, exp: payload.exp + 86400 * 365 })).toString("base64url");
vectors.push({ name: "tampered payload (extended expiry)", token: extended + "." + sig, installId: installA, expect: "BAD_SIGNATURE" });
const swap = Buffer.from(JSON.stringify({ ...payload, iid: installB })).toString("base64url");
vectors.push({ name: "tampered payload (other install ID)", token: swap + "." + sig, installId: installA, expect: "BAD_SIGNATURE" });
const badSig = good.slice(0, -4) + (good.endsWith("AAAA") ? "BBBB" : "AAAA");
vectors.push({ name: "broken signature", token: badSig, installId: installA, expect: "BAD_SIGNATURE" });
vectors.push({ name: "garbage token", token: "not-a-token", installId: installA, expect: "MALFORMED" });
vectors.push({ name: "empty token", token: "", installId: installA, expect: "MALFORMED" });
const wrongVer = Buffer.from(JSON.stringify({ ...payload, v: 2 })).toString("base64url");
vectors.push({ name: "payload with wrong version and reused signature", token: wrongVer + "." + sig, installId: installA, expect: "BAD_SIGNATURE" });

// Expired key: issue a 1 second key, activate, wait, use the token that was valid at activation.
const k2 = await post("/admin/create", { ttlSeconds: 1, note: "token vector test (expired)" }, true);
createdIds.push(k2.data.keys[0].id);
const act2 = await post("/activate", { key: k2.data.keys[0].key, installId: installA });
if (act2.status !== 200) throw new Error("activate (short) failed: " + JSON.stringify(act2));
await sleep(2100);
vectors.push({ name: "expired token", token: act2.data.token, installId: installA, expect: "EXPIRED" });

// Clean up: revoke the test keys.
for (const id of createdIds) await post("/admin/revoke", { id }, true);

writeFileSync(out, JSON.stringify({ now: Math.floor(Date.now() / 1000), vectors }, null, 2));
console.log(`Wrote ${vectors.length} vectors to ${out}; revoked keys ${createdIds.join(", ")}`);
