# Kaleido license server

Cloudflare Worker + D1 database that issues and validates Kaleido license keys.
Deployed at `https://kaleido-license.kaleido-9nya.workers.dev` (workers.dev subdomain `kaleido-9nya`).

## Files

| File | Purpose |
| --- | --- |
| `src/worker.js` | Worker: `/activate`, `/validate`, `/admin/create`, `/admin/list`, `/admin/revoke`, `/admin/reset`, `GET /health` |
| `schema.sql` | D1 schema (`licenses`, `devices`, `rate_limits`) |
| `wrangler.toml` | Worker config: D1 binding `DB` -> database `mod-licenses`, public key var |
| `admin.js` | Admin CLI: `create`, `list`, `revoke`, `reset` |
| `tools/gen-keys.mjs` | Generates the Ed25519 key pair (private key only to a file) |
| `test/license-test.mjs` | End-to-end server tests (47 checks) |
| `test/make-token-vectors.mjs`, `test/java/TokenCheck.java` | Mod-side token and offline grace tests (15 checks) |

## Secrets and keys

Never commit or print these. They live outside Git:

- `SIGNING_KEY` (Worker secret): Ed25519 private key, PKCS#8 DER, base64. `wrangler secret put SIGNING_KEY`
- `ADMIN_SECRET` (Worker secret): random 32-byte hex string. `wrangler secret put ADMIN_SECRET`
- `PUBLIC_KEY` (plain var in `wrangler.toml`): Ed25519 public key, SPKI DER, base64. The same value is in the mod (`dev.kaleido.license.LicenseToken.PUBLIC_KEY_B64`).
- `license-server/.dev.vars` (gitignored): `LICENSE_SERVER`, `ADMIN_SECRET` for the admin CLI and tests.

Rotating the key pair: generate a new pair, `wrangler secret put SIGNING_KEY`, update `PUBLIC_KEY` in `wrangler.toml` and in `LicenseToken.java`, deploy, rebuild the mod. Old tokens stop verifying.

## Setup from scratch

```bash
npx wrangler login
npx wrangler d1 create mod-licenses            # copy database_id into wrangler.toml
npx wrangler d1 execute mod-licenses --file=schema.sql --remote
node tools/gen-keys.mjs key.b64                # prints the public key; keep key.b64 private
npx wrangler secret put SIGNING_KEY < key.b64  # then delete key.b64
npx wrangler secret put ADMIN_SECRET           # random secret
# set PUBLIC_KEY in wrangler.toml, then:
npx wrangler deploy
```

The first deploy also needs a workers.dev subdomain (Cloudflare dashboard -> Workers & Pages -> onboarding, or `PUT /accounts/{id}/workers/subdomain`).

## Admin CLI

```bash
node admin.js create --days 30 [--note "customer"] [--count 1]
node admin.js list
node admin.js revoke <id|key>
node admin.js reset  <id|key>
```

The CLI reads `LICENSE_SERVER` and `LICENSE_ADMIN_SECRET` from the environment or from `.dev.vars`.
`create` prints the key once; the server stores only its SHA-256 hash. `reset` removes the device
bindings of a key, so it can be activated on 2 devices again. `revoke` disables the key for good.

## API

All endpoints are `POST` with a JSON body (max 4 KB). Errors are `{"ok":false,"error":"code"}`.

| Endpoint | Body | Answer |
| --- | --- | --- |
| `/activate` | `{key, installId}` | `{ok, token, expiresAt, devicesUsed, devicesMax}` or `invalid_key` / `revoked` / `expired` / `device_limit` |
| `/validate` | `{token, installId}` | `{ok, token, expiresAt}` or `invalid_token` / `revoked` / `expired` / `device_reset` |
| `/admin/create` | `{days?, ttlSeconds?, count?, note?}` + `X-Admin-Secret` | `{ok, keys:[{id, key, expiresAt}]}` |
| `/admin/list` | `{}` + `X-Admin-Secret` | `{ok, now, licenses:[{id, key(hint), createdAt, expiresAt, expired, revoked, note, devices}]}` |
| `/admin/revoke` | `{id}` or `{key}` | `{ok, id, revoked}` |
| `/admin/reset` | `{id}` or `{key}` | `{ok, id, devicesRemoved}` |

- Keys have the shape `KLD-XXXX-XXXX-XXXX-XXXX` (Crockford base32, 80 random bits). Input is
  accepted in lower case, with or without dashes.
- A key can be active on at most 2 install IDs. Activating again on a known device does not use a slot.
- Tokens are `base64url(payload).base64url(signature)`: Ed25519 over the payload, payload JSON
  `{v:1, lid:<license id>, iid:<install id>, iat, exp}`. `exp` is the key expiry. The mod verifies
  the signature, the install ID and the expiry, and allows 3 days offline after the last good check.
- Rate limit: per IP and route, fixed 1-minute window: activate 20, validate 60, admin 120.
- No request body, key or token is logged.

## Tests

```bash
# server (against the deployed Worker; uses .dev.vars)
node test/license-test.mjs

# mod-side verifier + grace window (Java 21+; needs gson on the classpath)
node test/make-token-vectors.mjs vectors.json
javac -cp gson.jar -d out ../src/main/java/dev/kaleido/license/LicenseToken.java test/java/TokenCheck.java
java -cp "gson.jar;out" TokenCheck vectors.json
```
