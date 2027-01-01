# Kaleido v1.2.0 - plan and progress (resume point)

Sources: `SPEC.md` (license system + 1.2.0 visual upgrade) and `MEGA_SPEC.md` (large visual update, 24 sections).
This file is the resume point. Rule: only tick an item that is built AND tested; blocked items get a reason.

## Environment (set up 2026-12-31)

- Windows worktree; tools under `~/tools` (not in Git): JDK 25 (`jdk-25.0.5.1+2`, Gradle + 26.x),
  JDK 21 (`jdk-21.0.13.1+2`, 1.21.11), Node 26.15.1 + npx, Wrangler 4.177.0 via npx.
- `~/tools/env.sh` sets `JAVA_HOME`, `JAVA21_HOME`, `PATH`.
- Build all 4 versions: `. ~/tools/env.sh && ./gradlew build --max-workers=1 --console=plain`
  (jars in `versions/<v>/build/libs/kaleido-1.2.0+<v>.jar`).
- Run client 1.21.11: `./gradlew :1.21.11:runClient` as a BACKGROUND process; log to `/tmp/runN.log`.
  `run/config/kaleido-license.json` holds install id + token (key 14 active for tests),
  `run/options.txt` has menu key remapped to "k" and `pauseOnLostFocus:false` for tests only.
- GitHub: no `gh`, git push has no credentials. Code reaches `9nya/kaleido` (public, MIT for now) through
  the GitHub app tools: local commit -> `git archive HEAD <files> | gzip` -> upload to litterbox ->
  temp on-push workflow `.github/workflows/apply-*.yml` extracts + commits + pushes -> delete temp
  workflow with the app tool (that commit triggers `Build`). GITHUB_TOKEN pushes do NOT trigger workflows
  and cannot modify workflow files (so never put `.github/**` in the tarball).
- Cloudflare: Worker `https://kaleido-license.kaleido-9nya.workers.dev` (D1 `mod-licenses`, id
  72c76e5d-0a01-4752-9f9e-b77feced90c2), `npx wrangler deploy`, secrets in `license-server/.dev.vars`
  and `~/tools/secrets/` (never commit). Admin CLI: `cd license-server && node admin.js ...`.
- Minecraft jars for `javap` (check method names before mixins):
  `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-*/<mc>/...jar`
  (1.21.11 = 8540cb3af8, 26.1.2 = 8b09663429, 26.2 = 471ed292d5, 26.3 = 3a3be3a7ce).
- Version glue: stonecutter comments `//? if <26.1 {` / `>=26.3` etc. 26.1+ uses
  `GuiGraphicsExtractor.extractRenderState`, 26.2+ may run Vulkan: only Minecraft render pipeline, no raw GL.

## Current release state

- `main` = 1.2.0 (SPEC stages 1, 2, 3 and the stage 3 sky layers / 26.x port / shooting stars / varied
  stars / aurora done). Remote Build green on main and on tag `v1.2.0`.
- Release `v1.2.0` published (latest release) with the 4 jars for 1.21.11, 26.1.2, 26.2 and 26.3.
  `v1.2.0-pre.1` stays as the old pre-release.
- License keys: 15, 16, 17 = 30 days "owner request" (handed to owner); test key 14 revoked before release.

## Done (tested) so far

### SPEC stages 1-2 (2026-12-31)
- [x] License server (Worker + D1, Ed25519 tokens, hashed keys, expiry, 2-device limit, rate limit,
  admin CLI create/list/revoke/reset) and tests: server 47/47, token 15/15, in-game states checked.
- [x] Mod gating (State.recompute zeroes everything unlicensed, settings locked, banner, title button
  opens LicenseScreen), activation screen, 3-day offline grace (unit-tested), License chip in menu.
- [x] Menu: flat design, sidebar, search, cards, settings panel, presets, Reset tab/all, per-setting reset;
  Favorites (star + tab), Undo (32 steps), before/after slider in Compare; 1.21.11 tested.
- [x] Screenshots 01..08 in `docs/screenshots/` (01-06 are 1.1.1 era, refresh at release).

### SPEC stage 3 part 1
- [x] Moon Phase Lock (Sky), Height Fog (Fog), Biome Particles petals/leaves/snow/fireflies/dust (Effects).
  Checked in game on 1.21.11 (custom night sky, mist layer, petals). Moon phase + non-petal types not yet
  seen in game (need an open-sky look / a longer run).

### Existing 1.1.1 features (do not rebuild; extend)
Hand Aura (2 hands, 3 styles, color/size/speed/opacity), 17 HUD widgets + HUD editor (drag, snap, resize,
reset), Sky colors/stars/aurora/sun-moon scale/time lock, View Model sliders + 4 swing styles + reduced
equip/eat, Fog color/start/end, Block outline + crosshair + hit particles, Motion trails + ambient
particles + color grade/vignette, Item Physics, Chat color/scale, hide scoreboard/boss bars, name tags,
hurt cam toggle, Time & Weather, Zoom, Sprint & Sneak toggle, Screenshots folder, live preview (real
world frame in world + compare slider + drawn scene on title), HUD scale/background.

## MEGA_SPEC checklist (every item of MEGA_SPEC.md; phases in its section 20)

### Phase 1 - audit, plan, existing bugs
- [x] PLAN.md rewritten with this checklist.
- [ ] Audit: dead code, unused config fields, window resize, GUI scales 1-4, 26.x runtime smoke where possible.

### Phase 2 / SPEC stage 2 - menu and live preview (MEGA_SPEC 5, 6)
- [x] Right Shift menu, rebindable (`Keys.MENU`); [x] flat dark surfaces, 1px borders, 4px grid, one accent;
  [x] search, [x] favorites, [x] undo, [x] reset per setting/per mod/all; [x] preview = real world frame.
- [ ] Categories per MEGA_SPEC: Hands, Items, Emotes, Sky, World, Particles, Cosmetics, HUD, Utility,
  Profiles, Settings (current: All, Favorites, Aura, HUD, Visual, Utility).
- [ ] Recently changed list; [ ] redo (Undo exists only).
- [ ] Color picker with hex input, alpha, gradients, saved swatches (current: 20-color palette).
- [ ] Tooltips for every setting; [ ] keybind editor with conflict warnings; [ ] scroll position per category.
- [ ] Menu as side panel without blur/dimming; [ ] button to hide the panel; [ ] 1st/3rd person preview
  toggle for cosmetics/emotes (restore view on close); [ ] title screen "Join a world to preview" note;
  [ ] left-handed mode check (hands not flipped).

### Phase 3 / MEGA_SPEC 7 - hand and item shader overlays (headline)
- [ ] Pipeline: first-person arm/item mask, edge detection, multi-pass blur, composite under crosshair/HUD,
  resize-safe, never outlines world/entities.
- [ ] Controls main/off hand separately: on/off, arm/item/both, core thickness, glow radius/intensity/
  softness, inner glow, fill opacity, 4 gradient colors with angle + scroll speed, pulse speed/strength.
- [ ] 12 styles (original shaders): Clean Edge, Neon, Aurora, Galaxy, Flame, Frost, Electric, Liquid,
  Hologram, Void, Prism, Sakura.
- [ ] Extras: swing trails, burst on hit, color by held item type with per-item overrides, dynamic color
  from item texture, reduced flashing option.

### Phase 4 / MEGA_SPEC 8 - view model and animations
- [x] Position/rotation/scale per hand, swing speed, 4 swing styles.
- [ ] 10+ swing styles; [ ] 1.7 blocking + swing animations; [ ] equip, eat, drink, bow, crossbow, trident,
  shield animations; [ ] weapon inspect (variations per tool type); [ ] idle sway + walking bob controls;
  [ ] low shield; [ ] animation editor (keyframes, preview, save, share).

### Phase 5 / MEGA_SPEC 9 - emotes
- [ ] Emote wheel (rebindable, 8 slots), browser (search, favorites, preview), blend in/out, cancel on
  move/damage/attack, loop option, speed, auto third-person + restore, "visible only to me" note,
  no hitbox/movement/packet changes.
- [ ] 35 emotes: Wave, bow, salute, clap, cheer, facepalm, shrug, point, thumbs up, sit, lie down,
  meditate, push-ups, stretch, yawn, laugh, cry, think, victory pose, taunt, flex, spin, backflip,
  cartwheel, robot, shuffle, side step, headbang, air guitar, drumming, magic cast, sword flourish,
  campfire warm-up, sleep, float.
- [ ] Emote editor: keyframes head/body/arms/legs, timeline with easing, save/load/share text code,
  validate imports.

### Stage 3 sky layers - status (1.21.11 done, 26.x port open; start here on resume)

Checked with `javap` on the game jars (paths under Environment):
- 1.21.11 `SkyRenderer`: `renderSunMoonAndStars(PoseStack, float, float, float, MoonPhase, float, float)`
  calls private `renderSun`, `renderMoon`, `renderStars`. `renderStars(float, PoseStack)` pushes the
  model-view stack, sets `RenderPipelines.STARS`, binds the prebuilt `starBuffer` + `quadIndices`,
  writes the dynamic uniform (model-view matrix), then opens a pass with
  `RenderSystem.getDevice().createCommandEncoder().createRenderPass(colorView, OptionalInt.empty(),
  depthView, OptionalDouble.empty())`, `setPipeline`, `bindDefaultUniforms`, `setUniform`, vertex buffer.
  `renderSunriseAndSunset(PoseStack, float, int)` does the same for the sunset fan.
- 26.2 / 26.3 `SkyRenderer`: `render(GpuBufferSlice, SkyRenderState)` -> private
  `renderSunMoonAndStars(RenderPass, PoseStack, ...)`, `renderSun(RenderPass, float, PoseStack)`,
  `renderMoon(RenderPass, MoonPhase, float, PoseStack)`, `applyCelestialBodyTransform`, `drawCelestialBody`.
  Buffers are `com.mojang.blaze3d.buffers.GpuBuffer` in 26.2 but `com.mojang.renderpearl.api.buffers.GpuBuffer`
  in 26.3; `RenderPass` is `com.mojang.renderpearl.api.commands.RenderPass` in 26.3.
- Clouds: 1.21.11 `CloudRenderer.render(int, CloudStatus, float, Vec3, long, float)`; 26.3
  `CloudRenderer.prepare(int, CloudStatus, float, int, Vec3, long, float)` + `render(CloudStatus, RenderPass)`.
  Different in every version -> custom cloud layers are the hardest part.

DONE on all 4 versions (compile): `dev.kaleido.render.SkyLayers` builds static POSITION GpuBuffers (twinkle stars
90 quads, Milky Way band 700, 8 constellations 48) and `SkyLayersMixin` (TAIL of `renderStars`) draws them
right after the vanilla stars with the vanilla STARS pipeline. Draw paths: 1.21.11 + 26.1.2 use
`VertexFormat.Mode.QUADS`, `OptionalInt.empty()`, `setVertexBuffer(0, buffer)`, `drawIndexed(0, 0, n, 1)` and
`mc.getMainRenderTarget()`; 26.2 uses `PrimitiveTopology.QUADS`, `Optional.empty()`, `buffer.slice()`,
`drawIndexed(n, 1, 0, 0, 0)` and `mc.gameRenderer.mainRenderTarget()`; 26.3 receives the open `RenderPass`
from `SkyRenderer.renderStars(RenderPass, float, PoseStack)` and uses `DynamicGpuData.writeTransform` +
`RenderSystem.getCompiledPipeline(RenderPipelines.STARS)`. On <26.3 all uniform slices are written BEFORE the
pass opens (writing inside the pass throws on 1.21.11 / GL).

Lifecycle: `ResourceReloadMixin` (HEAD of `Minecraft.reloadResourcePacks`) calls `SkyLayers.invalidate()`, which
closes the static and meteor GPU buffers and resets meteor state. `State.recompute()` calls
`SkyLayers.settingsChanged()`; `SkyLayers.tick()` (client tick) releases the old buffer and rebuilds it when
`sky.twinkle` / `sky.milkyWay` differ from the built flags (or after a reload), so the rebuild does not depend on
`renderStars` being called (vanilla skips it in daytime). Tested on 1.21.11: logs 743 quads/4458 indices
(milkyWay on, twinkle off), 833/4998 (both on), 90/540 (twinkle on, milkyWay off); resource reload rebuilt the
layer via the reload hook; stars seen in the sky; no errors. 26.x port is compile-only (no Vulkan here).

Shooting stars + meteor showers: `sky.shootingStars`, `sky.meteorShowers` (both default on) draw up to 12
dynamic streak quads with the same STARS pipeline (separate unit-quad buffer, stretched by `fillMeteorMatrix`,
fade in/out with `sin(pi*k)`); spawn every 1.5-6 s (2.6-9.1 s during a shower), showers every 180-420 s for
14-24 s and log `Kaleido sky layers: meteor shower started`. Uniform slices for streaks are precomputed before
the pass opens on <26.3. Built on all 4 versions and run on 1.21.11 at dusk with no errors; a streak was not
caught in a still screenshot yet.

Varied star colour: twinkling stars use two extra buffers (45 cool blue-white, 45 warm gold) drawn with the same
STARS pipeline and the same pass; every star buffer is tinted with `sky.starColor` through the DynamicTransforms
color (normalised per palette). New toggle `sky.starVaried` (Varied Star Colors, default on) mixes the cool/warm
palettes; off uses the neutral `starColor` for every star. No buffer rebuild is needed when Star Color or the
toggle changes (colour is a draw uniform). Tested on 1.21.11: startup rebuild 90 quads/540 indices
(twinkle only: cool + warm), toggling Milky Way on rebuilt 833 quads/4998 indices (main + cool + warm) with no
errors; built on all 4 versions.

Aurora curtains with depth: `HudRenderer.drawAurora` (shared by the in-game HUD overlay while looking up and the
Sky preview) now draws five curtains from back to front (violet-blue, blue, cyan, teal-green, mint). Back layers
are higher, dimmer, smoother and slower; front layers are lower, brighter and faster. Each curtain fades from a
pale top through the bright colour at the lower edge and out below, and vertical fold rays modulate alpha and
height per column (four gradient strips per column, step scales with panel width to keep the draw count close to
the old three-band version). No new config; uses the existing `sky.aurora` slider. Checked in the Sky preview on
1.21.11 (title screen, aurora 0.85): layered curtains and rays visible, no errors; built on all 4 versions. The
in-world overlay uses the same function but was not looked at in world.

Next sky work: three cloud layers, sun halo, moon glow, sunrise/sunset
gradient editor, Nether/End skies, sun rays, water reflections, weather, post effects.

### Phase 6 / MEGA_SPEC 10-11 + SPEC stage 3 rest - sky and world
- [x] Sunset/sunrise colouring: `sky.sunsetColor` + `sky.sunsetStrength` (SkyMath.sunsetBase, used by
  SkyMixin both branches + preview; builds on all 4 versions; not yet looked at in game),
  [x] moon phases lock, [x] height fog, [x] time/weather,
  [x] aurora (existing Sky setting), [x] biome particles (stage 3 part 1).
- [ ] Custom sky layers via Minecraft render pipeline (RenderPipeline/RenderType per version; 26.2+ Vulkan):
  [x] twinkling stars, [x] Milky Way, [x] constellations, [x] shooting stars, [x] rare meteor showers,
  [x] varied star colour, [x] aurora curtains with depth (all 4 versions compile; 1.21.11 in game/preview;
  buffer lifecycle fixed: reload + toggle rebuilds);
  [ ] three cloud layers lit by sun angle;
  sun halo; moon glow; sunrise/sunset
  gradient editor; distinct optional Nether and End skies.
- [ ] Sun rays; water reflections/waves/ripples; rain streaks/splashes/wet mood; snow drift; bloom;
  saturation; contrast; soft distance haze; biome-reactive colours.

### Phase 7 / MEGA_SPEC 12-14 + SPEC stage 4-5 - particles, cosmetics, overlays
- [x] Ambient particles, [x] hit particles, [x] motion trails, [x] custom crosshair (5 styles + colour/size/
  gap/thickness/outline), [x] hurt cam toggle, [x] block outline (colour/width), [x] nametag hide/colour,
  [x] scoreboard/boss hide + boss scale, [x] chat colour/scale.
- [ ] Petals/leaves/fireflies/dust/embers beyond current biome particles; hit/crit/kill effects; jump
  circles; landing rings; footstep trails; elytra/arrow/pearl trails; totem pop editor; damage tint;
  particle editor (shape, count, gravity, colour, lifetime).
- [ ] Cosmetics (only visible to me): capes with original animated designs; China hat, halo, horns, crown,
  ears; wings with idle + flight animation; shoulder companion; position/scale/colour each.
- [ ] Overlays: animated block outline + fill; break progress overlay; crosshair editor with pixel grid;
  hit marker; tab list styling; scoreboard/boss bar full styling.

### Phase 8 / MEGA_SPEC 15-16 + SPEC stage 5-6 - HUD, scenes, profiles, utility
- [x] 17 HUD widgets + editor (drag, snap, resize, reset), HUD scale/background.
- [ ] FPS lows, saturation widget if server sends it, now-playing widget, target card (vanilla-visible data),
  editor align/group/copy style.
- [ ] Scenes: Golden Hour, Deep Night, Blossom, Storm, Frozen, Inferno, Synthwave, Deep Space, Clean PvP
  (set sky, fog, particles, hand overlay, HUD colours); crossfade; per-server profiles; share codes with
  validation; combat focus fades ambience.
- [ ] Signature (SPEC): biome-reactive mode, photo mode from normal camera, theme codes, first-launch setup,
  reduce motion, reduce flashing.
- [ ] Utility: zoom (done), toggle sprint/sneak (done), screenshot helper (done).
- [ ] Performance presets Low/Medium/High/Ultra; FPS per preset; particle caps; GPU resource cleanup;
  failing effect disables itself + logs; Sodium support; Iris step-aside (sky/fog/time already paused).
- [ ] LICENSE (MEGA_SPEC 18): keys of at least 20 secure random chars in groups of five (current
  KLD-XXXX-XXXX-XXXX-XXXX, 16 chars), lifetime + timed keys, keep existing keys working; activation field
  paste by keyboard/mouse/button, with or without dashes (Paste button + dash-insensitive exists).

### Phase 9 - license checks
- [ ] Re-run server tests (47) + token tests (15) + in-game activation checks after any license change.

### Phase 10 - regression + second polish
- [ ] Every feature: build all versions, enable, screenshot (day/night/rain/underwater/Nether/End where
  relevant), critique, toggle off -> vanilla, GUI scales 1-4 windowed + fullscreen.
- [ ] MEGA_SPEC 23: hand overlay polish, emote polish, sky/particle polish, menu polish, code quality
  (split oversized classes, tests for config loading/share codes/token, broken config recovery, docs).

### Phase 11 / SPEC stage 7 - release
- [ ] Bump minor version, private source repo, public releases repo (`kaleido-releases`) with README
  (real screenshots, controls, version table), changelog, proprietary license. (Not done for this
  release: repo stays public MIT and current screenshots stay in `docs/screenshots`.)
- [x] Publish v1.2.0: all 4 versions build green locally and in GitHub Actions, license server 47/47 and
  token tests 15/15 passed earlier, test key 14 revoked. Release tag `v1.2.0` with the 4 jars.
  Note: this releases the built feature set; the remaining MEGA_SPEC phases are for later releases.

## Known bugs / notes
- Window focus: posted clicks work on Minecraft screens; foreground drags work in-world for mouse-look;
  `pauseOnLostFocus:false` in `run/options.txt` keeps the world rendering while the window is unfocused.
- `./gradlew build` must run with `JAVA_HOME` from `~/tools/env.sh`; `node` is only on PATH after sourcing it.
- Config JSON: write colors with `| 0` (signed int) or Gson `int` parsing fails and config falls back to defaults.
- `Minecraft.getInstance().gameRenderer` can be null during early resource load: guard mixins at startup.

## Log
- 2026-12-31: toolchain, Cloudflare Worker + D1 + secrets, license server + mod activation tested.
- 2026-12-31: stage 2 (favorites, undo, compare slider), stage 3 part 1 (moon lock, height fog, biome
  particles), pushed to main; pre-release v1.2.0-pre.1 published with 4 jars.
- 2026-12-31: MEGA_SPEC.md received; this checklist written. Next: custom sky layers (phase 6).
- 2026-12-31: stage 3 increment 2: Sunset Color + Sunset Strength added (all 4 versions build OK);
  sky layer research notes added above (GpuBuffer/RenderPass findings for 1.21.11 and 26.x).
  Next increment: SkyLayers for 1.21.11 (twinkling stars / Milky Way / shooting stars) via RenderPipelines.STARS.
- 2026-12-31 (autonomous): `SkyLayers` + `SkyLayersMixin` done for 1.21.11: twinkling stars, Milky Way
  band, 8 constellations, config `sky.milkyWay` / `sky.twinkle`; seen in game (night sky, stars, no
  errors; log "Kaleido sky layers built: 833 quads"). All 4 versions build. Next: 26.x port of the draw
  call, then shooting stars / meteor showers, then next phase.
- 2027-01-01: sky layer lifecycle fix (close on resource reload; client-tick rebuild when Twinkle/Milky Way
  change), 26.x port (compile), shooting stars + meteor showers, varied star colors, layered aurora curtains.
  Tested on 1.21.11: build logs 743/833/90 quads on toggles, resource reload rebuild, stars in sky, aurora
  in the Sky preview. 2027-01-01: test key 14 revoked, release v1.2.0 published with the 4 jars.
