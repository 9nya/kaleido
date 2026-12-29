# Kaleido

A client-side visual customization mod for Minecraft Java Edition. Kaleido adds a custom in-game studio (press **Right Shift**) with toggles, sliders, color pickers, search, live preview and JSON presets for a set of purely cosmetic effects.

Kaleido is **visual only**. It has no ESP, x-ray, fullbright, reach or automation. Every feature has an on/off switch, and a feature that is off costs one boolean check.

## Screenshots

No in-game screenshots yet: the mod was built in a headless environment without a display or GPU, so the visuals could not be captured. See [Status](#status).

## Features

| Category | What you get |
| --- | --- |
| **Sky** | Gradient colors (top and horizon), star density and color, aurora band, sun and moon size, visual time-of-day override. |
| **View Model** | Position, rotation and scale for the main hand and the off hand separately, swing speed, swing style, reduced equip and eating animations. |
| **Fog** | Fog color, strength and start/end distance. Fog is only ever moved closer or thinner than vanilla; it never reaches farther. |
| **Target** | Block outline color and width, custom crosshair (color, size, gap, thickness, style, outline), hit particles with color, count and size. |
| **Effects** | Motion trails, ambient particles, color grading with tint and vignette, zoom with smooth easing (hold **C**). |
| **HUD** | Movable FPS counter, coordinates, armor, potion effects and keystrokes, on a dark translucent HUD background. A layout editor lets you drag widgets, right-click to toggle one, and press Done. |

### The menu

- **Right Shift** opens and closes the menu. Rebind it in **Options → Controls → Kaleido** (the zoom key is also there).
- Dark translucent panels, animated category sidebar, accent color dots, search field, smooth row and slider animations.
- Every setting has a reset button. **Reset tab** and **Reset all** are in the footer.
- **Presets** opens the preset popup: save the current settings as a named preset, load one, or delete one. Three built-in presets are included (Midnight, Sunset, Neon).
- Settings are saved to `config/kaleido.json`; presets go to `config/kaleido-presets.json`.

## Install

1. Install **Fabric Loader 0.20 or newer** for your Minecraft version.
2. Put **Fabric API** for the same Minecraft version in your `mods` folder.
3. Put the Kaleido jar that matches your Minecraft version in your `mods` folder.
4. Start the game and press **Right Shift**.

Kaleido is a client mod. It does not need to be on the server, and it does not change gameplay.

## Versions

| Jar | Minecraft | Java | Fabric API (built against) | Notes |
| --- | --- | --- | --- | --- |
| `kaleido-1.0.0+1.21.11.jar` | 1.21.11 | 21 | 0.141.7+1.21.11 | Obfuscated game; Mojang mappings in the build. |
| `kaleido-1.0.0+26.1.2.jar` | 26.1.x | 25 | 0.155.5+26.1.2 | Unobfuscated game. |
| `kaleido-1.0.0+26.2.jar` | 26.2 | 25 | 0.161.2+26.2 | Unobfuscated game. |
| `kaleido-1.0.0+26.3.jar` | 26.3 | 25 | 0.170.0+26.3 | Unobfuscated game. |

All four jars come from one codebase (Stonecutter multi-version pre-processor) and one `./gradlew build`.

## Compatibility

- **Rendering:** Kaleido draws only through Minecraft's GUI and render pipeline APIs. It never calls raw OpenGL. This keeps it compatible with the 26.2+ Vulkan renderer.
- **Sodium:** No known conflict. Kaleido does not replace the chunk renderer or terrain pipeline.
- **Iris:** Kaleido touches the Iris API only when Iris is installed, and only through guarded reflection. While an Iris shader pack is in use, Kaleido pauses its sky (gradient, stars, aurora, sun/moon size) and fog tweaks so the shader pack keeps its own look. The menu shows "Iris shaders on - sky + fog paused". Everything else (HUD, crosshair, view model, outline, effects) stays available. When no shader pack is in use, the tweaks work as normal.
- **Misplaced hooks:** Mixin injectors are not set to hard-require, so a small game update that moves a method cannot crash the game on its own; the hook is skipped and the rest of the mod still loads.

## Build from source

Requirements: Gradle 9.9.1, JDK 25 (Gradle runner and 26.x compile) and JDK 21 (1.21.11 compile). Gradle downloads the rest. If the Gradle wrapper is not present in your checkout, run `gradle wrapper --gradle-version 9.9.1` once, or use `gradle` instead of `./gradlew`.

```bash
gradle build --max-workers=1
```

Jars are written to `versions/<minecraft>/build/libs/`. GitHub Actions runs the same build for every push (`.github/workflows/build.yml`).

## Status

- All four version jars compile and pass Gradle's build step, and every mixin target (class, method and shadowed field) was checked against the decompiled game sources for its version.
- **The mod was not launched in game.** The build environment has no display server, no OpenGL/Vulkan driver and no GPU, so the menu, HUD and every visual feature are not yet verified at runtime. Expect possible mixin or rendering issues on first launch; the in-game look has never been seen.

## Links

- Repository: <https://github.com/9nya/kaleido>
- Releases: <https://github.com/9nya/kaleido/releases>

## License

MIT. See [LICENSE](LICENSE).
