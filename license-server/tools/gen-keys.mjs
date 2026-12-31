#!/usr/bin/env node
// Generates the Ed25519 signing key pair for the license server.
// Usage: node tools/gen-keys.mjs <private-key-output-file>
// The private key (PKCS#8 DER, base64) is written only to the given file and never printed.
// The public key (SPKI DER, base64) is printed; it is safe to share and goes into wrangler.toml
// and into the mod.
import { generateKeyPairSync } from "node:crypto";
import { writeFileSync } from "node:fs";

const out = process.argv[2];
if (!out) {
  console.error("Usage: node tools/gen-keys.mjs <private-key-output-file>");
  process.exit(2);
}
const { publicKey, privateKey } = generateKeyPairSync("ed25519");
const privDer = privateKey.export({ format: "der", type: "pkcs8" });
const pubDer = publicKey.export({ format: "der", type: "spki" });
writeFileSync(out, privDer.toString("base64") + "\n", { mode: 0o600 });
console.log(pubDer.toString("base64"));
