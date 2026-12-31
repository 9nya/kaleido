# Kaleido v1.2.0 - plan and progress

Spec: `SPEC.md` (visual upgrade and license system). This file is the resume point.
Update it after every stage and after each finished step.

## Environment (set up 2026-12-31)

- Fresh Windows worktree; toolchain installed under `~/tools` (not in Git):
  - JDK 25 (`jdk-25.0.5.1+2`) for Gradle and 26.x, JDK 21 (`jdk-21.0.13.1+2`) for 1.21.11
  - Node 26.15.1 + npx, Wrangler 4.177.0 via `npx`
  - `~/tools/env.sh` sets `JAVA_HOME`, `JAVA21_HOME` and `PATH`
- Build: `. ~/tools/env.sh && ./gradlew build --max-workers=1 --console=plain`
- GitHub: `gh` is not installed. Git push has no stored credentials.
  Repo writes go through the GitHub app tools (account 9nya / github_gemul-hearts).
  Existing repos: `9nya/kaleido` (public, MIT, v1.1.1), `9nya/fishtts`.
- Cloudflare: connected app token could not read the account (auth errors).
  Wrangler OAuth login is used instead (`npx wrangler login`).

## Stage status

| Stage | Name | Status |
| --- | --- | --- |
| 1 | License server and activation screen | DONE (2 in-game checks open, see log) |
| 2 | Menu and live preview | DONE |
| 3 | Sky and world | not started |
| 4 | Hands, items and combat cosmetics | not started |
| 5 | Player cosmetics, overlays, HUD and utility | not started |
| 6 | Signature features and performance | not started |
| 7 | Release | not started |

## Stage 1 - license server and activation screen

Steps:
1. [x] `license-server/` Worker + `wrangler.toml` + `schema.sql`
   - D1 `mod-licenses` (id 72c76e5d-0a01-4752-9f9e-b77feced90c2) bound as `DB`, schema applied with `--remote`
   - Ed25519 key pair + random admin secret set with `wrangler secret put` (values only in ~/tools/secrets and license-server/.dev.vars, both outside Git)
   - Endpoints: `POST /activate`, `POST /validate`, `POST /admin/create`, `/admin/list`,
     `/admin/revoke`, `/admin/reset`, `GET /health`
   - Keys stored as SHA-256 hashes only; random keys `KLD-XXXX-XXXX-XXXX-XXXX`
   - Expiry, 2-device limit, rate limiting (per IP, per minute), revoked flag
   - Signed token: `base64url(payload).base64url(ed25519_sig)` bound to install ID
   - Deployed: https://kaleido-license.kaleido-9nya.workers.dev (workers.dev subdomain `kaleido-9nya` registered)
2. [x] `admin.js` CLI: `create --days 30`, `list`, `revoke`, `reset` (tested against the deployment)
3. [x] Wrangler: OAuth login, D1 create, schema, secrets, deploy, health check
4. [x] License server tests: `license-server/test/license-test.mjs` 47/47 pass on the live Worker
   (valid, wrong key, tampered token, wrong install ID, 2-device limit + third device, revoked,
   admin reset, expired, admin auth, batch create, rate limit)
5. [x] Mod-side token verifier `LicenseToken` + `License` manager (install ID, Ed25519 verify with
   embedded public key, 3-day offline grace, activate/validate calls, periodic refresh)
   - `license-server/test/java/TokenCheck.java` 15/15 pass (valid, other install, tampered payload,
     broken signature, garbage/empty, expired, grace boundaries)
6. [x] Mod: activation screen `LicenseScreen` (key input, Paste button, Activate, status, offline note);
   `State.recompute()` gates every feature on `License.isLicensed()`, `Schema` refuses changes while
   unlicensed, `KaleidoScreen` shows an amber "Not activated" banner with an Activate button,
   title button opens `LicenseScreen` when unlicensed. Startup is never blocked.
7. [x] Build all 4 versions (BUILD SUCCESSFUL), launched 1.21.11: activation screen checked in game
   for not activated, key not found, expired, revoked, device limit, reset + re-activate and activated;
   added a License button to the menu header (text chip on wide layout, tag icon on narrow layout);
   screenshot saved as docs/screenshots/07-license.png (shows the revoked test key from the test run).
   Not verified in game: in-world menu "Not activated" banner + settings lock (test desktop focus got in
   the way), live offline run (grace window unit-tested only).
8. [x] README/CHANGELOG/license-server/README, PLAN.md updated; commit + push (done below)

## Stage 2 - menu and live preview
1. [x] Before/after slider: `Preview.split` (0.15..0.85), 1px line + grab handle in Compare mode,
   click or drag inside the preview to move it, hint text "Drag: slider".
2. [x] Favorites: `Config.favorites` list, star button on each card (hit box left of the switch),
   `Schema.categories()` gains `favorites` (sidebar icon "star" in `Icons`), filter in `visibleMods()`.
3. [x] Undo: header button ("Undo") + stack of up to 32 `Config` snapshots in `KaleidoScreen`;
   `pushUndo()` before card toggle, mod reset, setting toggle, slider drag, choice, color, preset load;
   `Config.replace` restores and saves. Empty stack shows "Nothing to undo".
4. [x] Build all 4 versions: BUILD SUCCESSFUL.
5. [x] Launched 1.21.11 client: activated test key 14 from the license screen, opened the menu from the
   title screen at 2560x1392 (wide layout): Undo button, Favorites tab + pinned Fog card, card stars,
   Compare slider (click reposition; handle visible), Undo round trip verified. Screenshot:
   `docs/screenshots/08-menu.png` (1280x720). Window focus quirks: the OS drag tool could not deliver a
   drag to the unfocused game window, so the drag path of the slider was not confirmed end to end.

## Later stages (summary)

- 2: menu + live preview polish: real render code, orientation, before/after slider.
- 3: sky and world: clouds, stars, Milky Way, shooting stars, aurora, halos, moon
  phases, sunrise/sunset, height fog, sun rays, biome particles, rain ripples, water
  reflections/waves, bloom, color grading, saturation, vignette, client time/weather.
- 4: hands/items/combat: view model, 3D hand, 6+ swing styles, 1.7 animations, low
  shield, low fire, weapon inspect, hand/item glow outline, custom glint, item
  physics, hit particles, hit/kill effects, damage tint, hurt cam, totem pop,
  crosshair editor, hit marker, target HUD.
- 5: player cosmetics (capes, hats incl. China hat, wings, halo, jump circles,
  landing rings, trails, arrow/pearl trails), overlays (outline/fill, break
  progress, nametag, scoreboard, boss bar, tab list, chat), HUD (CPS, keystrokes,
  FPS, ping, coords, direction, biome, clock, session, memory, server, armor,
  potions, item counter, combo, reach, saturation, now-playing + editor), utility
  (zoom, sprint/sneak toggle, screenshot helper).
- 6: Scenes, crossfades, biome-reactive, photo mode, theme codes, combat focus,
  first-launch setup, reduce motion/flashing, performance presets (Low/Medium/High),
  Iris step-aside, FPS per preset.
- 7: private source repo, public releases repo (`kaleido-releases`) with README,
  changelog, real screenshots, proprietary license; v1.2.0 release with 4 jars.

## Log

- 2026-12-31: toolchain installed; baseline build ok; wrangler OAuth login approved.
- 2026-12-31: Cloudflare Worker deployed, D1 `mod-licenses` created + schema, secrets set.
  Server tests 47/47 pass, token tests 15/15 pass. Started (accidentally) before the
  account's workers.dev subdomain existed -> TLS failed until `kaleido-9nya.workers.dev`
  registered via the API and the certificate was issued.
- 2026-12-31: license bug found by tests: key normalisation stripped "KLD" prefix after
  O/I/L mapping, which turned "L" into "1" -> fixed in worker.js, redeployed.
- 2026-12-31: mod-side license system + activation screen built for all 4 versions and
  tested in game on 1.21.11 (see step 7). Stage 1 is complete except the two in-game
  checks listed there.
- Test keys used during stage 1 were revoked on the server (ids 1..13). `license-server/.dev.vars`
  and `~/tools/secrets/*` hold the admin secret and signing key; they are not in Git.
- 2026-12-31 stage 2: favorites, undo, before/after slider added; built all versions; tested in game
  (1.21.11, title-screen menu); commit + push done. Stage 2 done. Test key 14 ("stage 2 test") is
  still active for later in-game tests; revoke it before release.
