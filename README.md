# Kaleido

A client-side visual customization mod for Minecraft Java Edition. Kaleido adds a custom studio (press **Right Shift** in game, or the **Kaleido** button on the title screen) with mod cards, a live preview, per-mod settings and presets for cosmetic effects, a hand aura and 17 HUD widgets.

Kaleido is **visual only**. It has no x-ray, ESP, fullbright, freelook, autoclicker or reach changes. Every feature has an on/off switch.

> **Version 1.2.0 is in development** (license system, visual upgrade). The published release is still **v1.1.1**.

## Screenshots

All screenshots were taken in Minecraft 1.21.11 (Fabric, software rendering under Xvfb). The menu screenshots show the live preview with the real game frame.

| | |
| --- | --- |
| ![Menu with Hand Aura and live preview](docs/screenshots/01-menu-hand-aura.png) Hand Aura with the live preview (real world frame) | ![Sky preview](docs/screenshots/02-preview-sky.png) Sky settings with the live preview |
| ![HUD settings and preview](docs/screenshots/03-hud-settings.png) HUD card and the live preview of the enabled widgets | ![HUD editor](docs/screenshots/04-hud-editor.png) HUD editor |
| ![In-game HUD](docs/screenshots/05-ingame-hud.png) All 17 HUD widgets in game | ![Title screen button](docs/screenshots/06-title-button.png) Kaleido button on the title screen |
| ![Activation screen](docs/screenshots/07-license.png) License activation screen (shown with a revoked test key) | ![Menu 1.2.0](docs/screenshots/08-menu.png) Menu with Favorites, Undo and the before/after slider |

## Features

### Menu
- Flat dark surfaces, one accent color, 1px borders, 2px corners, 4px spacing grid, pixel icons drawn in code.
- Category sidebar (All, Favorites, Aura, HUD, Visual, Utility), search bar, grid of mod cards with on/off switches, settings panel for the selected mod.
- Favorites: the star on a card pins the mod; pinned mods are listed under Favorites (saved in `kaleido.json`).
- Undo: the Undo button in the header steps back through your last 32 changes (card switches, settings, sliders, colors, resets, loaded presets).
- Short animations (about 150 ms) for hover, toggles, sliders and tab changes.
- Works at every GUI scale and window size. On narrow windows the preview opens with the preview button next to the search bar.
- Existing settings from 1.0.0 keep working; presets are unchanged.

### Live preview
- **Real world**: in a world the preview shows the actual game view. Every frame, right before the GUI is drawn, the finished world and first-person hand frame is copied into a preview texture and drawn in the canvas. Sky, fog, time, weather, zoom, view model and effects therefore look exactly as they do in game, and the frame updates as you change settings.
- **Real overlays**: the HUD widgets (with live values), the crosshair, chat, boss bars, scoreboard, name tag demo, hand aura particles and hit particles are drawn on top with the same shared code as in game.
- **Controls**: drag to pan, scroll to zoom, item button (Sword / Pickaxe / Apple / Block), Day / Night, Compare (before | after), Reset.
- **Before/after slider**: with Compare on, left of the line shows the vanilla look and right of it the current settings; drag the line (or click anywhere in the preview) to move the split.
- **Drawn scene**: on the title screen (there is no world behind the title screen), with Day / Night or Compare on, and for the Hurt Cam mod, the preview uses a drawn scene instead. That scene uses the same sky color/star/sun/moon math, aurora, hand aura and HUD renderers as the game; the hand, held item, grass and other players in it are 2D drawings. The "before" half of Compare shows vanilla defaults.

### Mods
| Group | Mod | What it does |
| --- | --- | --- |
| Aura | **Hand Aura** | Particle aura around the first-person hands. Separate main hand and off hand toggles, each with its own style (Embers, Orbit, Motes), color, size, speed and opacity. |
| HUD | **HUD** | 17 widgets: FPS, CPS left, CPS right (rolling 1-second window), keystrokes, ping, coordinates, direction, biome, clock, session timer, memory, server address, armor status, potion effects, item counter, combo, reach display (past hits only). Background toggle, HUD scale, per-widget scale, and **Open HUD Editor**: drag (4px grid and edge snap), corner resize, right-click toggle, reset. |
| Visual | **Sky** | Zenith and horizon colors, blend, sunset color and strength, star density and color, varied star colors, twinkling stars, Milky Way and constellations, shooting stars, meteor showers, aurora, sun/moon size, visual time-of-day, moon phase lock (8 phases). |
| Visual | **View Model** | Main hand and off hand position, rotation, scale, swing speed and style, reduced equip/eat animations. |
| Visual | **Fog** | Fog color, strength and start/end distance (never farther than vanilla), plus a height fog mist layer (color, world height, strength). |
| Visual | **Outline & Crosshair** | Block outline color and width, crosshair style (color, size, gap, thickness, outline) and hit particles. |
| Visual | **Effects** | Motion trails, ambient particles, color grade (tint and vignette), biome particles (petals, leaves, snow, fireflies, dust; type and density), zoom (hold **C**). |
| Visual | **Item Physics** | Dropped items freeze in place instead of spinning and bobbing. |
| Visual | **Chat** | Chat text color, background toggle and scale. |
| Visual | **Scoreboard & Boss Bars** | Hide the scoreboard sidebar, tint its background, hide boss bars, boss bar scale. |
| Visual | **Name Tags** | Hide name tags or tint them. |
| Visual | **Hurt Cam** | Remove or scale the camera tilt on damage. |
| Visual | **Time & Weather** | Client-side time of day and weather (clear, rain, thunder). |
| Utility | **Zoom** | Smooth zoom on the zoom key. |
| Utility | **Sprint & Sneak** | Optional toggle keys that hold the vanilla sprint/sneak keys while active. |
| Utility | **Screenshots** | Open the screenshot folder, or copy the path of the latest screenshot. |

### Keys
- **Right Shift**: open/close the menu. **C**: zoom. Toggle sprint and toggle sneak keys exist in the menu and in **Options → Controls → Kaleido**. All are rebindable.

## License

Kaleido 1.2.0 needs a license key to turn its features on.

- **Activate:** click **Kaleido** on the title screen while not activated, or the **License** button in the menu header. Type or paste your key (`KLD-XXXX-XXXX-XXXX-XXXX`) and press **Activate**. The key is checked online once; the license key itself is never stored.
- **Offline:** after a successful check the game works offline for up to 3 days. After that it needs one online check to continue.
- **Devices:** one key works on up to 2 installations. A seller can reset the devices of a key so it can be activated again.
- **Not activated:** all features are off, the menu shows an amber "Not activated" banner, and the game starts normally without crashing.
- **What is sent:** only the key (on activation), the signed token and a random install ID. The token is an Ed25519-signed message verified with a public key built into the mod.
- The license server (Cloudflare Worker + D1) lives in [`license-server/`](license-server/README.md).

## Install

1. Install **Fabric Loader 0.20 or newer** for your Minecraft version.
2. Put **Fabric API** for the same Minecraft version in your `mods` folder.
3. Put the Kaleido jar that matches your Minecraft version in your `mods` folder.
4. Start the game and press **Right Shift**, or click **Kaleido** on the title screen.

Kaleido is a client mod. It does not need to be on the server.

## Versions

| Jar | Minecraft | Java | Fabric API (built against) |
| --- | --- | --- | --- |
| `kaleido-1.1.1+1.21.11.jar` | 1.21.11 | 21 | 0.141.7+1.21.11 |
| `kaleido-1.1.1+26.1.2.jar` | 26.1.x | 25 | 0.155.5+26.1.2 |
| `kaleido-1.1.1+26.2.jar` | 26.2 | 25 | 0.161.2+26.2 |
| `kaleido-1.1.1+26.3.jar` | 26.3 | 25 | 0.170.0+26.3 |

All four jars come from one codebase (Stonecutter) and one `./gradlew build`.

## Compatibility

- **Rendering:** only Minecraft's GUI and render pipeline APIs, never raw OpenGL.
- **Iris:** while an Iris shader pack is in use, Kaleido pauses the sky and fog tweaks and the time override; the menu shows a note. Other mods stay available. Tested without Iris installed here.
- **Sodium:** not tested in this environment.
- **Mixin hooks:** not hard-required; a moved method skips that hook instead of crashing the game.

## Build from source

Requirements: Gradle 9.9.1, JDK 25 (Gradle runner and 26.x compile) and JDK 21 (1.21.11 compile).

```bash
gradle build --max-workers=1
```

Jars are written to `versions/<minecraft>/build/libs/`. GitHub Actions runs the same build for every push and attaches the jars to `v*` tags.

## Status

- **Verified in game (1.21.11, release 1.1.1 features, software rendering under Xvfb):** the title-screen Kaleido button, the redesigned menu, category tabs, search, mod cards and switches, sliders, the live preview in a world (real game frame for Hand Aura, Sky and HUD, with the aura, HUD widget and crosshair overlays, drag pan and scroll zoom), the drawn preview from the title screen, all 17 HUD widgets with real values, the in-game aura particles, the HUD editor (drag, resize, right-click toggle, reset, done) and the custom sky rendering in the world.
- **Verified in game for 1.2.0 (1.21.11, Windows, Gradle client):** the license screen (1.21.11, key entry, Paste button, Enter to activate) with not activated, key not found, expired key, revoked key, device limit reached, reset then re-activate, and activated states; the startup re-check clearing the license when a key was revoked. Server tests 47/47 and mod-side token tests 15/15 pass (valid, wrong, expired, revoked, third device, tampered token, offline grace window).
- **Verified in game for 1.2.0 stage 2 (1.21.11, Windows, Gradle client):** the header Undo button (toggle a mod card, Undo puts it back and shows "Undone"; empty stack shows "Nothing to undo"), the card star and the Favorites category, the Compare slider (clicking in the preview moves the before/after line; dragging the line was not confirmed because the drag tool could not reach the unfocused window; mouseDragged uses the same handler).
- **Verified in game for 1.2.0 stage 3 (1.21.11, Windows, Gradle client):** sky layers (twinkling stars, Milky Way, constellations, shooting stars, meteor showers, varied star colors): the layer is built at startup, closed and rebuilt on resource reload, and rebuilt immediately when Twinkling Stars or Milky Way change (log shows 743 / 833 / 90 quads for Milky Way only, both on, twinkle only); the separate cool and warm star buffers draw in the same pass; stars visible in the twilight sky; no errors. The layered aurora curtains were checked in the Sky preview (not in the in-world overlay). The 26.1.2 / 26.2 / 26.3 sky layer paths compile only.
- **Not checked in game for 1.2.0:** the "Not activated" banner and settings lock inside the in-game menu (needs a world; the menu was opened only from the title screen), a live offline run (grace window covered by unit tests only), and the 26.1.2 / 26.2 / 26.3 jars (compile only, no Vulkan driver here).
- **Built but not run:** the 26.1.2, 26.2 and 26.3 jars compile and pass the Gradle build, but this environment has no Vulkan driver, so they were not launched.
- **Not checked in a live game:** hurt cam removal, item physics, chat color/scale, scoreboard and boss bar changes, name tag styling, weather override and the time-of-day override, zoom, toggle sprint/sneak, screenshot helper, multiplayer values (ping and server address with a real server), Iris and Sodium compatibility. These compile and their hooks target the decompiled 1.21.11, 26.1.2, 26.2 and 26.3 sources, but they were not exercised at runtime.

## Links

- Repository: <https://github.com/9nya/kaleido>
- Releases: <https://github.com/9nya/kaleido/releases>

## License

MIT. See [LICENSE](LICENSE).
