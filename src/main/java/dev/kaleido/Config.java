package dev.kaleido;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All Kaleido settings. Saved as JSON in config/kaleido.json, presets in config/kaleido-presets.json.
 * Purely cosmetic: every value here only changes what the local player sees.
 * Field names from 1.0.0 are kept so old configs and presets keep working; new fields fall back to defaults.
 */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance = new Config();

    public int accent = 0xFF3F8CFF;
    public String currentPreset = "Default";
    public List<String> favorites = new ArrayList<>();

    public Sky sky = new Sky();
    public ViewModel viewModel = new ViewModel();
    public Fog fog = new Fog();
    public Target target = new Target();
    public Effects effects = new Effects();
    public Hud hud = new Hud();
    public Aura aura = new Aura();
    public Utility utility = new Utility();
    public ItemPhysics itemPhysics = new ItemPhysics();
    public Chat chat = new Chat();
    public Overlay overlay = new Overlay();
    public NameTags nameTags = new NameTags();
    public HurtCam hurtCam = new HurtCam();
    public TimeWeather timeWeather = new TimeWeather();

    public static class Sky {
        public boolean enabled = false;
        public int topColor = 0xFF0B1026;
        public int horizonColor = 0xFF3B2A7A;
        public float starDensity = 1.0f;
        public int starColor = 0xFFBFD9FF;
        public boolean starVaried = true;
        public float aurora = 0.0f;
        public float sunScale = 1.0f;
        public float moonScale = 1.0f;
        public boolean timeOverride = false;
        public float timeOfDay = 0.75f;
        public float horizonBlend = 0.65f;
        public int sunsetColor = 0xFFFF8A4D;
        public float sunsetStrength = 0.7f;
        public boolean milkyWay = true;
        public boolean twinkle = true;
        public boolean shootingStars = true;
        public boolean meteorShowers = true;
        public boolean moonLock = false;
        /** 0 Full Moon, 1 Waning Gibbous, 2 Third Quarter, 3 Waning Crescent, 4 New Moon, 5 Waxing Crescent, 6 First Quarter, 7 Waxing Gibbous. */
        public int moonPhase = 0;
    }

    public static class ViewModel {
        public boolean enabled = false;
        public float mainX = 0.0f;
        public float mainY = 0.0f;
        public float mainZ = 0.0f;
        public float mainRotX = 0.0f;
        public float mainRotY = 0.0f;
        public float mainRotZ = 0.0f;
        public float mainScale = 1.0f;
        public float offX = 0.0f;
        public float offY = 0.0f;
        public float offZ = 0.0f;
        public float offRotX = 0.0f;
        public float offRotY = 0.0f;
        public float offRotZ = 0.0f;
        public float offScale = 1.0f;
        public float swingSpeed = 1.0f;
        public int swingStyle = 0; // 0 Classic, 1 Slash, 2 Spin, 3 Reverse
        public boolean reduceEquip = false;
        public boolean reduceEat = false;
    }

    public static class Fog {
        public boolean enabled = false;
        public int color = 0xFF1B2A4A;
        public float strength = 0.6f;
        public float start = 32.0f;
        public float end = 128.0f;
        public boolean heightEnabled = false;
        public int heightColor = 0xFFC9D6E4;
        public float height = 64.0f;
        public float heightStrength = 0.7f;
    }

    public static class Target {
        public boolean outlineEnabled = false;
        public int outlineColor = 0xFF00E5FF;
        public float outlineWidth = 2.5f;
        public boolean crosshairEnabled = false;
        public int crosshairColor = 0xFFFFFFFF;
        public int crosshairStyle = 0; // 0 Cross, 1 Dot, 2 Circle, 3 Cross+Dot, 4 X
        public float crosshairSize = 10.0f;
        public float crosshairGap = 3.0f;
        public float crosshairThickness = 2.0f;
        public boolean crosshairOutline = true;
        public boolean hitEnabled = false;
        public int hitColor = 0xFFFF5C8A;
        public int hitCount = 10;
        public float hitSize = 0.8f;
    }

    public static class Effects {
        public boolean trailsEnabled = false;
        public int trailColor = 0xFF7C5CFF;
        public float trailIntensity = 1.0f;
        public boolean ambientEnabled = false;
        public int ambientColor = 0xFF9BE7FF;
        public float ambientDensity = 1.0f;
        public boolean gradeEnabled = false;
        public int gradeTint = 0xFFFFB86B;
        public float gradeStrength = 0.18f;
        public float gradeVignette = 0.35f;
        public boolean biomeEnabled = false;
        /** 0 Petals, 1 Leaves, 2 Snow, 3 Fireflies, 4 Dust. */
        public int biomeType = 0;
        public float biomeDensity = 1.0f;
        public float zoomFov = 0.35f;
        public float zoomEase = 0.22f;
    }

    /** HUD widgets. Positions are GUI pixels; a negative X is an offset from the right screen edge. */
    public static class Hud {
        public boolean enabled = true;
        public boolean background = true;
        public float scale = 1.0f;
        public float[] elScale = {1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f};

        public boolean fps = false;
        public float fpsX = 6.0f, fpsY = 6.0f;
        public boolean coords = false;
        public float coordsX = 6.0f, coordsY = 24.0f;
        public boolean armor = false;
        public float armorX = 6.0f, armorY = 42.0f;
        public boolean potions = false;
        public float potionsX = 6.0f, potionsY = 60.0f;
        public boolean keystrokes = false;
        public float keystrokesX = -130.0f, keystrokesY = 80.0f;

        public boolean cpsLeft = false;
        public float cpsLeftX = 240.0f, cpsLeftY = 6.0f;
        public boolean cpsRight = false;
        public float cpsRightX = 240.0f, cpsRightY = 24.0f;
        public boolean ping = false;
        public float pingX = 240.0f, pingY = 42.0f;
        public boolean direction = false;
        public float directionX = 240.0f, directionY = 60.0f;
        public boolean biome = false;
        public float biomeX = 240.0f, biomeY = 78.0f;
        public boolean clock = false;
        public float clockX = 240.0f, clockY = 96.0f;
        public boolean session = false;
        public float sessionX = 240.0f, sessionY = 114.0f;
        public boolean memory = false;
        public float memoryX = 240.0f, memoryY = 132.0f;
        public boolean server = false;
        public float serverX = 240.0f, serverY = 150.0f;
        public boolean item = false;
        public float itemX = 240.0f, itemY = 168.0f;
        public boolean combo = false;
        public float comboX = 240.0f, comboY = 186.0f;
        public boolean reach = false;
        public float reachX = 240.0f, reachY = 204.0f;
    }

    /** Hand aura: particles around the first person hands, configured per hand. */
    public static class Aura {
        public boolean enabled = false;
        public boolean mainEnabled = true;
        public int mainStyle = 0; // 0 Embers, 1 Orbit, 2 Motes
        public int mainColor = 0xFF3F8CFF;
        public float mainSize = 1.0f;
        public float mainSpeed = 1.0f;
        public float mainOpacity = 0.8f;
        public boolean offEnabled = true;
        public int offStyle = 0;
        public int offColor = 0xFF3F8CFF;
        public float offSize = 1.0f;
        public float offSpeed = 1.0f;
        public float offOpacity = 0.8f;
    }

    public static class Utility {
        public boolean enabled = false;
        public boolean zoomEnabled = true;
        public boolean toggleSprint = false;
        public boolean toggleSneak = false;
        public boolean screenshotHelper = true;
    }

    public static class ItemPhysics {
        public boolean enabled = false;
    }

    public static class Chat {
        public boolean enabled = false;
        public boolean colorEnabled = false;
        public int color = 0xFFFFFFFF;
        public float scale = 1.0f;
    }

    public static class Overlay {
        public boolean enabled = false;
        public boolean scoreboardHide = false;
        public boolean bossHide = false;
        public float bossScale = 1.0f;
    }

    public static class NameTags {
        public boolean enabled = false;
        public boolean hide = false;
        public boolean colorEnabled = false;
        public int color = 0xFFFFFFFF;
    }

    public static class HurtCam {
        public boolean enabled = false;
    }

    public static class TimeWeather {
        public boolean enabled = false;
        public int weather = 0; // 0 Vanilla, 1 Clear, 2 Rain, 3 Thunder
    }

    public static Config get() {
        return instance;
    }

    public static void load() {
        Path file = configDir().resolve("kaleido.json");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Config loaded = GSON.fromJson(r, Config.class);
                if (loaded != null) {
                    instance = loaded;
                    instance.fixNulls();
                }
            } catch (Exception e) {
                KaleidoClient.LOGGER.warn("Could not read kaleido.json, using defaults", e);
                instance = new Config();
            }
        }
        State.recompute();
    }

    public static void save() {
        try {
            Files.createDirectories(configDir());
            try (Writer w = Files.newBufferedWriter(configDir().resolve("kaleido.json"), StandardCharsets.UTF_8)) {
                GSON.toJson(instance, w);
            }
        } catch (IOException e) {
            KaleidoClient.LOGGER.warn("Could not save kaleido.json", e);
        }
    }

    private static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private void fixNulls() {
        if (favorites == null) favorites = new ArrayList<>();
        if (sky == null) sky = new Sky();
        if (viewModel == null) viewModel = new ViewModel();
        if (fog == null) fog = new Fog();
        if (target == null) target = new Target();
        if (effects == null) effects = new Effects();
        if (hud == null) hud = new Hud();
        if (aura == null) aura = new Aura();
        if (utility == null) utility = new Utility();
        if (itemPhysics == null) itemPhysics = new ItemPhysics();
        if (chat == null) chat = new Chat();
        if (overlay == null) overlay = new Overlay();
        if (nameTags == null) nameTags = new NameTags();
        if (hurtCam == null) hurtCam = new HurtCam();
        if (timeWeather == null) timeWeather = new TimeWeather();
        if (hud.elScale == null || hud.elScale.length < 17) {
            float[] grown = new float[17];
            java.util.Arrays.fill(grown, 1f);
            if (hud.elScale != null) System.arraycopy(hud.elScale, 0, grown, 0, Math.min(hud.elScale.length, 17));
            hud.elScale = grown;
        }
    }

    /** Replaces the live config with the given one (used by reset and presets). */
    public static void replace(Config source) {
        source.fixNulls();
        instance = source;
        save();
        State.recompute();
    }

    public static Config copyOf(Config c) {
        Config copy = GSON.fromJson(GSON.toJson(c), Config.class);
        if (copy == null) copy = new Config();
        copy.fixNulls();
        return copy;
    }

    public static Config defaults() {
        return new Config();
    }

    public static boolean isFavorite(String id) {
        return instance.favorites.contains(id);
    }

    public static void toggleFavorite(String id) {
        if (!instance.favorites.remove(id)) instance.favorites.add(id);
        save();
    }

    // ------------------------------------------------------------------ presets

    public static final class PresetStore {
        public Map<String, Config> presets = new LinkedHashMap<>();
    }

    private static PresetStore store;

    private static PresetStore store() {
        if (store == null) {
            store = new PresetStore();
            Path file = configDir().resolve("kaleido-presets.json");
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    PresetStore loaded = GSON.fromJson(r, PresetStore.class);
                    if (loaded != null && loaded.presets != null) store = loaded;
                } catch (Exception e) {
                    KaleidoClient.LOGGER.warn("Could not read kaleido-presets.json", e);
                }
            }
            DefaultPresets.fill(store);
        }
        return store;
    }

    public static List<String> presetNames() {
        return new ArrayList<>(store().presets.keySet());
    }

    public static boolean applyPreset(String name) {
        Config c = store().presets.get(name);
        if (c == null) return false;
        Config copy = copyOf(c);
        copy.currentPreset = name;
        replace(copy);
        return true;
    }

    public static String savePreset(String name) {
        Config copy = copyOf(instance);
        copy.currentPreset = name;
        store().presets.put(name, copy);
        instance.currentPreset = name;
        savePresetStore();
        save();
        return name;
    }

    public static void deletePreset(String name) {
        if (store().presets.size() <= 1) return;
        store().presets.remove(name);
        savePresetStore();
    }

    private static void savePresetStore() {
        try {
            Files.createDirectories(configDir());
            try (Writer w = Files.newBufferedWriter(configDir().resolve("kaleido-presets.json"), StandardCharsets.UTF_8)) {
                GSON.toJson(store, w);
            }
        } catch (IOException e) {
            KaleidoClient.LOGGER.warn("Could not save kaleido-presets.json", e);
        }
    }

    /** Built-in presets, added only when they are missing. */
    private static final class DefaultPresets {
        static void fill(PresetStore store) {
            addIfMissing(store, "Midnight", c -> {
                c.accent = 0xFF8B5CF6;
                c.sky.enabled = true;
                c.sky.topColor = 0xFF05060F;
                c.sky.horizonColor = 0xFF3A2C7C;
                c.sky.starDensity = 1.8f;
                c.sky.starColor = 0xFFCFE3FF;
                c.sky.aurora = 0.75f;
                c.sky.horizonBlend = 0.8f;
                c.effects.ambientEnabled = true;
                c.effects.ambientColor = 0xFF9BE7FF;
                c.effects.gradeEnabled = true;
                c.effects.gradeTint = 0xFF5B6CFF;
                c.effects.gradeStrength = 0.12f;
                c.target.crosshairEnabled = true;
                c.target.crosshairColor = 0xFFB9A7FF;
                c.target.crosshairStyle = 3;
                c.target.outlineEnabled = true;
                c.target.outlineColor = 0xFF8B5CF6;
                c.hud.fps = true;
                c.hud.coords = true;
            });
            addIfMissing(store, "Sunset", c -> {
                c.accent = 0xFFFF8A5B;
                c.sky.enabled = true;
                c.sky.topColor = 0xFF2B1B5A;
                c.sky.horizonColor = 0xFFFF7E5F;
                c.sky.starDensity = 0.6f;
                c.sky.starColor = 0xFFFFD9A8;
                c.sky.sunScale = 1.35f;
                c.sky.horizonBlend = 0.9f;
                c.sky.timeOverride = true;
                c.sky.timeOfDay = 0.5f;
                c.fog.enabled = true;
                c.fog.color = 0xFFFF8E6E;
                c.fog.strength = 0.45f;
                c.fog.start = 48.0f;
                c.fog.end = 160.0f;
                c.effects.gradeEnabled = true;
                c.effects.gradeTint = 0xFFFFA36B;
                c.effects.gradeStrength = 0.2f;
                c.effects.gradeVignette = 0.45f;
                c.hud.coords = true;
                c.hud.armor = true;
            });
            addIfMissing(store, "Neon", c -> {
                c.accent = 0xFF00E5FF;
                c.effects.trailsEnabled = true;
                c.effects.trailColor = 0xFF00E5FF;
                c.effects.trailIntensity = 1.6f;
                c.effects.ambientEnabled = true;
                c.effects.ambientColor = 0xFFFF4FD8;
                c.effects.gradeEnabled = true;
                c.effects.gradeTint = 0xFF00E5FF;
                c.effects.gradeStrength = 0.1f;
                c.target.crosshairEnabled = true;
                c.target.crosshairColor = 0xFF00E5FF;
                c.target.crosshairStyle = 2;
                c.target.crosshairSize = 8.0f;
                c.target.outlineEnabled = true;
                c.target.outlineColor = 0xFFFF4FD8;
                c.target.outlineWidth = 3.0f;
                c.target.hitEnabled = true;
                c.target.hitColor = 0xFFFF4FD8;
                c.hud.fps = true;
                c.hud.keystrokes = true;
            });
        }

        private static void addIfMissing(PresetStore store, String name, java.util.function.Consumer<Config> setup) {
            if (store.presets.containsKey(name)) return;
            Config c = new Config();
            c.currentPreset = name;
            setup.accept(c);
            store.presets.put(name, c);
        }
    }
}
