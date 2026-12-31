#!/usr/bin/env node
// Kaleido license admin CLI.
//
// Usage:
//   node admin.js create --days 30 [--count 1] [--note "customer"] [--ttl-seconds N]
//   node admin.js list
//   node admin.js revoke <id|key>
//   node admin.js reset  <id|key>
//
// Settings come from the environment, or from license-server/.dev.vars (KEY=VALUE lines):
//   LICENSE_SERVER        e.g. https://kaleido-license.example.workers.dev
//   LICENSE_ADMIN_SECRET  the admin secret (same value as the Worker secret ADMIN_SECRET)
//
// The admin secret is never printed. Keys are printed once on create.

import { readFileSync, existsSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));

function loadDevVars() {
  const out = {};
  const file = join(here, ".dev.vars");
  if (!existsSync(file)) return out;
  for (const line of readFileSync(file, "utf8").split(/\r?\n/)) {
    const m = /^([A-Z0-9_]+)=(.*)$/.exec(line.trim());
    if (m) out[m[1]] = m[2].replace(/^"|"$/g, "");
  }
  return out;
}

const devVars = loadDevVars();
const SERVER = (process.env.LICENSE_SERVER || devVars.LICENSE_SERVER || "http://127.0.0.1:8787").replace(/\/+$/, "");
const SECRET = process.env.LICENSE_ADMIN_SECRET || devVars.LICENSE_ADMIN_SECRET || devVars.ADMIN_SECRET || "";

function usage(code = 2) {
  console.error("Usage: node admin.js <create --days 30 | list | revoke <id|key> | reset <id|key>>");
  process.exit(code);
}

function parseArgs(argv) {
  const opts = { _: [] };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a.startsWith("--")) {
      const key = a.slice(2);
      const next = argv[i + 1];
      if (next === undefined || next.startsWith("--")) {
        opts[key] = true;
      } else {
        opts[key] = next;
        i++;
      }
    } else {
      opts._.push(a);
    }
  }
  return opts;
}

async function call(path, body) {
  if (!SECRET) {
    console.error("Missing LICENSE_ADMIN_SECRET (set it in the environment or in license-server/.dev.vars).");
    process.exit(1);
  }
  let res;
  try {
    res = await fetch(SERVER + path, {
      method: "POST",
      headers: { "content-type": "application/json", "x-admin-secret": SECRET },
      body: JSON.stringify(body || {}),
    });
  } catch (e) {
    console.error(`Cannot reach ${SERVER}: ${e.cause?.code || e.message}`);
    process.exit(1);
  }
  let data = null;
  try {
    data = await res.json();
  } catch {
    /* not JSON */
  }
  if (!res.ok || !data || data.ok === false) {
    console.error(`Request failed (HTTP ${res.status}): ${data?.error || "unknown error"}${data?.message ? " - " + data.message : ""}`);
    process.exit(1);
  }
  return data;
}

function fmtTime(sec) {
  if (!sec) return "-";
  return new Date(sec * 1000).toISOString().replace("T", " ").slice(0, 16) + " UTC";
}

function daysLeft(sec) {
  const d = (sec - Math.floor(Date.now() / 1000)) / 86400;
  if (d <= 0) return "expired";
  return d >= 1 ? Math.round(d) + "d left" : Math.round(d * 24) + "h left";
}

function isKey(s) {
  return /^KLD-[0-9A-Z-]{16,}$/i.test(s) || /^[0-9A-Za-z]{16}$/.test(s);
}

const opts = parseArgs(process.argv.slice(2));
const cmd = opts._[0];
if (!cmd) usage();

if (cmd === "create") {
  const body = {};
  if (opts["ttl-seconds"] !== undefined) body.ttlSeconds = Number(opts["ttl-seconds"]);
  else body.days = opts.days === undefined ? 30 : Number(opts.days);
  if (!Number.isFinite(body.ttlSeconds ?? body.days)) usage();
  body.count = opts.count === undefined ? 1 : Number(opts.count);
  if (opts.note !== undefined) body.note = String(opts.note);
  const data = await call("/admin/create", body);
  for (const k of data.keys) {
    console.log(`id=${k.id}  key=${k.key}  expires=${fmtTime(k.expiresAt)}`);
  }
  if (data.keys.length === 1) console.log("\nGive the key to the customer. It is shown only once.");
} else if (cmd === "list") {
  const data = await call("/admin/list", {});
  if (!data.licenses.length) {
    console.log("No licenses yet. Create one with: node admin.js create --days 30");
  } else {
    console.log("ID   KEY                        CREATED           EXPIRES           STATUS     DEVICES  NOTE");
    for (const l of data.licenses) {
      const status = l.revoked ? "revoked" : l.expired ? "expired" : daysLeft(l.expiresAt);
      const devs = l.devices.length ? `${l.devices.length}/2` : "0/2";
      console.log(
        String(l.id).padEnd(5) + l.key.padEnd(27) + fmtTime(l.createdAt).padEnd(18) + fmtTime(l.expiresAt).padEnd(18) +
          status.padEnd(11) + devs.padEnd(9) + (l.note || ""),
      );
    }
  }
} else if (cmd === "revoke" || cmd === "reset") {
  const target = opts._[1];
  if (!target) usage();
  const body = isKey(target) ? { key: target } : { id: Number(target) };
  if (!isKey(target) && !Number.isInteger(body.id)) {
    console.error("Target must be a numeric id or a KLD-... key.");
    process.exit(2);
  }
  const data = await call(cmd === "revoke" ? "/admin/revoke" : "/admin/reset", body);
  if (cmd === "revoke") console.log(`License ${data.id} revoked.`);
  else console.log(`License ${data.id}: removed ${data.devicesRemoved} device binding(s). The customer can activate again with the same key.`);
} else {
  usage();
}
