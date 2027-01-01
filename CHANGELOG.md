# Changelog

## 1.2.0 (in development)

### Menu and live preview
- Compare now uses a before/after slider: left of the line is the vanilla look, right is the current settings. Drag the line or click in the preview to move the split.
- Favorites: star button on every mod card, and a new Favorites entry at the top of the category sidebar. Pinned mods are saved.
- Undo: new header button that steps back through the last 32 changes (mod switches, settings toggles, sliders, choices, colors, resets, loaded presets).

### Sky and world (Stage 3, part 1)
- **Twinkling Stars** and **Milky Way & Constellations** (Sky): a second star layer drawn with the game's own star pipeline adds brighter twinkling stars, a faint Milky Way band and eight small constellation figures. The layer needs the custom sky and is hidden in daytime. Works on all four Minecraft versions; the GPU buffer is closed on resource reload and rebuilt when these toggles change.
- **Shooting Stars** and **Meteor Showers** (Sky): single shooting stars cross the night sky every few seconds, and every few minutes a short meteor shower starts with many more streaks. Both have their own switch and use the same star pipeline.
- **Varied Star Colors** (Sky): twinkling stars now mix cool blue-white and warm gold tints, both following the **Star Color** setting. Turn the switch off to give every star the same neutral color.
- **Aurora** (Sky): the aurora is now a stack of five layered curtains with depth, from violet-blue in the back to mint green in the front, with a pale top fade and vertical rays that drift and pulse. Back curtains are taller, dimmer and slower; front curtains are brighter and faster.
- **Sunset Color** and **Sunset Strength** (Sky): the sunrise/sunset glow now mixes the horizon color toward a separate sunset color, so dawn and dusk can be tinted without changing the rest of the sky. Used by the game sky on all versions and by the live preview.
- **Moon Phase Lock** (Sky): fixes the drawn moon phase on the client to Full, Waning Gibbous, Third Quarter, Waning Crescent, New, Waxing Crescent, First Quarter or Waxing Gibbous. Only what you see changes; world time and the server's moon phase are untouched.
- **Height Fog** (Fog): a mist layer at a chosen world height. Thickest when the camera is inside the layer, fades out about 20 blocks above or below. Own color and strength. Paused while an Iris shader pack is active.
- **Biome Particles** (Effects): client-side particles around the player: Petals, Leaves, Snow, Fireflies or Dust, with a density slider. Only spawns on your client.

### License system
- New Cloudflare Worker + D1 license server in `license-server/` (Ed25519 signed tokens, SHA-256 hashed keys, expiry, 2-device limit, rate limiting, admin create / list / revoke / reset, `admin.js` CLI). See `license-server/README.md`.
- New activation screen (**License**): key field with Paste, Activate / Check license now, clear status messages and an offline note. The Kaleido button on the title screen opens it while the mod is not activated; the menu header has a License button (wide layout) or icon (narrow layout) and shows an amber "Not activated" banner while unlicensed.
- Tokens are bound to a random install ID and verified locally with the embedded Ed25519 public key. Offline use works for up to 3 days after the last successful check. Only the key (on activation), the token and the install ID are sent; the key is never stored.
- While unlicensed every feature is off and settings cannot be changed, with a clear message. The game starts normally and never crashes because of the license.

## 1.1.1

### Live preview now shows the real game world
- In a world, the preview shows the actual game view instead of a drawn scene: the finished world and first-person hand frame is copied into a preview texture every frame (right before the GUI pass) and drawn in the canvas. Sky, fog, time, weather, zoom, view model, item physics and effects look exactly as they do in game, and the frame updates as settings change.
- The HUD widgets with live values, the crosshair, chat, boss bars, scoreboard, name tag demo, hand aura particles and hit particles are drawn on top of the real frame with the same shared code as in game.
- Drag now pans the view and scroll zooms in the real frame. Day / Night and Compare switch the preview to the drawn scene; the drawn scene is also still used on the title screen, where there is no world, and for Hurt Cam.
- New hooks: `GuiRendererMixin` (copies the frame), `PreviewWorld` (preview texture), and a texture blit in the `Draw` adapter (version specific, 1.21.11 through 26.3).
- README updated: preview description, status and the menu screenshots (01, 02, 03, 05) retaken with the real world frame.

## 1.1.0

### Menu redesign
- New flat, hand-built menu: dark surfaces, one accent color, 1px borders, 2px corners, a strict 4px spacing grid and consistent type sizes. No gradients, glows, emoji, blur or pill shapes.
- Pixel icons in one style, drawn in code (no texture files).
- Short time-based animations (about 150 ms) for hover, toggles, slider handles, switches and the sidebar/tab change.
- Category sidebar (All, Aura, HUD, Visual, Utility), search bar, a grid of mod cards with on/off switches, and a per-mod settings panel.
- Every setting keeps its reset button, plus Reset tab and Reset all in the footer. Presets popup is unchanged and old presets still load.
- Layout adapts to every GUI scale and window size: three columns on wide screens, and a preview toggle instead of a side preview on narrow windows.
- A **Kaleido** button on the title screen opens the menu and the live preview from the main menu. Right Shift still opens the menu in game.
- Your existing `config/kaleido.json` and `config/kaleido-presets.json` from 1.0.0 keep working. New settings have defaults.

### Live preview
- Large live preview panel beside the mods. It updates as you change settings, and can be dragged to rotate and scrolled to zoom.
- Buttons: item (Sword / Pickaxe / Apple), Day / Night, Compare (before | after), Reset.
- What is real: the preview calls the same draw code as the game for the crosshair, the HUD widgets, the hand aura, the sky colors/stars/sun/moon math and the aurora.
- What is a stand-in: the preview is a 2D panel, not the 3D world. The first-person hands and held item, grass, chat lines and other players are 2D drawings driven by the real settings. The "before" half of Compare uses vanilla defaults.

### Hand Aura
- Particle aura around the first-person hands, drawn by the same renderer in game and in the preview.
- Separate main hand and off hand toggles, with separate style (Embers, Orbit, Motes), color, size, speed and opacity for each.

### HUD
- 17 widgets, each with its own switch and position: FPS, CPS left, CPS right, keystrokes, ping, coordinates, direction, biome, clock, session timer, memory, server address, armor status, potion effects, item counter, combo and reach display.
- CPS uses a rolling 1-second window, counted separately for left and right click.
- Reach shows past hits only (the distance to the target you last hit). It never changes reach.
- Combo counts consecutive hits, and resets after 3 seconds without a hit.
- HUD background, HUD scale and per-widget size.
- HUD editor: drag widgets (snaps to the 4px grid and screen edges), drag the corner handle to resize, right-click to toggle, Reset and Done.

### Visual
- Sky: unchanged settings, plus visual time override is now independent of the sky gradient.
- View Model, Fog and Effects: unchanged settings.
- Outline & Crosshair: now also includes target hit particles from 1.0.0 (same settings).
- Item physics: dropped items freeze in place instead of spinning and bobbing.
- Chat: text color, background toggle and scale.
- Scoreboard & boss bars: hide the scoreboard sidebar, tint the scoreboard background, hide boss bars and change boss bar scale.
- Name tags: hide name tags, or tint them with a color.
- Hurt cam: remove the camera tilt when you take damage, or scale the tilt.
- Time & weather: client-side time-of-day and weather override (clear, rain, thunder).

### Utility
- Zoom: hold C (existing).
- Toggle sprint and toggle sneak: optional key toggles that hold the vanilla sprint/sneak keys for you while active.
- Screenshot helper: opens the screenshot folder and copies the path of the latest screenshot.

### Release
- Version bumped to 1.1.0 for Minecraft 1.21.11, 26.1.2, 26.2 and 26.3 (one codebase).
- README updated with real screenshots taken in 1.21.11.
- No cheats: nothing here changes reach, visibility of blocks or players, or sends input for you beyond the optional sprint/sneak key hold.

## 1.0.0
- First release: studio menu with Sky, View Model, Fog, Target (outline, crosshair, hit particles), Effects (trails, ambient particles, color grade, zoom) and HUD (FPS, coordinates, armor, potions, keystrokes), presets (Midnight, Sunset, Neon), in-game HUD editor.
