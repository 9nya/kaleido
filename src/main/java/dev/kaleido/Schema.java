package dev.kaleido;

import dev.kaleido.license.License;
import dev.kaleido.ui.HudEditorScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Declarative description of every mod and setting. The menu builds its cards and rows from this list.
 * A mod is a named group with its own on/off switch and its own settings.
 */
public final class Schema {
    private Schema() {}

    public enum Type { TOGGLE, SLIDER, COLOR, CHOICE, ACTION }

    public static final class Setting {
        public final String id;
        public final String label;
        public final String suffix;
        public final Type type;
        public final float min, max, step;
        public final String[] options;
        public final String[] optionLabels;

        private final Supplier<Object> getter;
        private final Consumer<Object> setter;
        private final Object defaultValue;
        private final Runnable action;

        Setting(String id, String label, String suffix, Type type, float min, float max, float step,
                String[] options, String[] optionLabels, Supplier<Object> getter, Consumer<Object> setter, Object defaultValue, Runnable action) {
            this.id = id;
            this.label = label;
            this.suffix = suffix;
            this.type = type;
            this.min = min;
            this.max = max;
            this.step = step;
            this.options = options;
            this.optionLabels = optionLabels;
            this.getter = getter;
            this.setter = setter;
            this.defaultValue = defaultValue;
            this.action = action;
        }

        public Object value() {
            return getter.get();
        }

        public void set(Object v) {
            if (setter != null && License.isLicensed()) {
                setter.accept(v);
                State.recompute();
            }
        }

        public void run() {
            if (action != null) action.run();
        }

        public boolean isDefault() {
            Object v = value();
            if (v instanceof Float f && defaultValue instanceof Float d) return Math.abs(f - d) < 1e-4f;
            return v.equals(defaultValue);
        }

        public void reset() {
            set(defaultValue);
        }
    }

    /** A mod: a card in the grid with its own toggle and its own settings panel. */
    public static final class Mod {
        public final String id;
        public final String name;
        public final String category;
        public final String icon;
        public final List<Setting> settings = new ArrayList<>();
        public final Runnable resetAll;

        private final Supplier<Boolean> enabledGetter;
        private final Consumer<Boolean> enabledSetter;

        Mod(String id, String name, String category, String icon, Supplier<Boolean> enabledGetter, Consumer<Boolean> enabledSetter, Runnable resetAll) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.icon = icon;
            this.enabledGetter = enabledGetter;
            this.enabledSetter = enabledSetter;
            this.resetAll = resetAll;
        }

        public boolean isEnabled() {
            return License.isLicensed() && Boolean.TRUE.equals(enabledGetter.get());
        }

        public void setEnabled(boolean on) {
            if (!License.isLicensed()) return;
            enabledSetter.accept(on);
            State.recompute();
        }

        public boolean toggle() {
            boolean now = !isEnabled();
            setEnabled(now);
            return now;
        }
    }

    public static final class Category {
        public final String id;
        public final String name;

        Category(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private static List<Category> categories;
    private static List<Mod> mods;

    public static List<Category> categories() {
        if (categories == null) {
            categories = List.of(
                    new Category("all", "All"),
                    new Category("favorites", "Favorites"),
                    new Category("aura", "Aura"),
                    new Category("hud", "HUD"),
                    new Category("visual", "Visual"),
                    new Category("utility", "Utility"));
        }
        return categories;
    }

    public static List<Mod> mods() {
        if (mods == null) mods = build();
        return mods;
    }

    public static Mod mod(String id) {
        for (Mod m : mods()) if (m.id.equals(id)) return m;
        return null;
    }

    private static List<Mod> build() {
        Config d = new Config();
        List<Mod> list = new ArrayList<>();

        // ------------------------------------------------------------ Hand Aura
        Mod aura = new Mod("aura", "Hand Aura", "aura", "aura",
                () -> Config.get().aura.enabled, v -> Config.get().aura.enabled = v,
                () -> { Config.get().aura = new Config.Aura(); State.recompute(); });
        add(aura, "aura.main", "Main Hand", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().aura.mainEnabled, v -> Config.get().aura.mainEnabled = (Boolean) v, d.aura.mainEnabled);
        add(aura, "aura.mainStyle", "Main Style", "", Type.CHOICE, 0, 2, 1,
                new String[]{"embers", "orbit", "motes"}, new String[]{"Embers", "Orbit", "Motes"},
                () -> (float) Config.get().aura.mainStyle, v -> Config.get().aura.mainStyle = Math.round((Float) v), (float) d.aura.mainStyle);
        add(aura, "aura.mainColor", "Main Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().aura.mainColor, v -> Config.get().aura.mainColor = (Integer) v, d.aura.mainColor);
        add(aura, "aura.mainSize", "Main Size", "x", Type.SLIDER, 0.4f, 2.0f, 0.05f, null, null,
                () -> Config.get().aura.mainSize, v -> Config.get().aura.mainSize = (Float) v, d.aura.mainSize);
        add(aura, "aura.mainSpeed", "Main Speed", "x", Type.SLIDER, 0.2f, 3.0f, 0.05f, null, null,
                () -> Config.get().aura.mainSpeed, v -> Config.get().aura.mainSpeed = (Float) v, d.aura.mainSpeed);
        add(aura, "aura.mainOpacity", "Main Opacity", "%", Type.SLIDER, 0.1f, 1.0f, 0.05f, null, null,
                () -> Config.get().aura.mainOpacity, v -> Config.get().aura.mainOpacity = (Float) v, d.aura.mainOpacity);
        add(aura, "aura.off", "Off Hand", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().aura.offEnabled, v -> Config.get().aura.offEnabled = (Boolean) v, d.aura.offEnabled);
        add(aura, "aura.offStyle", "Off Style", "", Type.CHOICE, 0, 2, 1,
                new String[]{"embers", "orbit", "motes"}, new String[]{"Embers", "Orbit", "Motes"},
                () -> (float) Config.get().aura.offStyle, v -> Config.get().aura.offStyle = Math.round((Float) v), (float) d.aura.offStyle);
        add(aura, "aura.offColor", "Off Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().aura.offColor, v -> Config.get().aura.offColor = (Integer) v, d.aura.offColor);
        add(aura, "aura.offSize", "Off Size", "x", Type.SLIDER, 0.4f, 2.0f, 0.05f, null, null,
                () -> Config.get().aura.offSize, v -> Config.get().aura.offSize = (Float) v, d.aura.offSize);
        add(aura, "aura.offSpeed", "Off Speed", "x", Type.SLIDER, 0.2f, 3.0f, 0.05f, null, null,
                () -> Config.get().aura.offSpeed, v -> Config.get().aura.offSpeed = (Float) v, d.aura.offSpeed);
        add(aura, "aura.offOpacity", "Off Opacity", "%", Type.SLIDER, 0.1f, 1.0f, 0.05f, null, null,
                () -> Config.get().aura.offOpacity, v -> Config.get().aura.offOpacity = (Float) v, d.aura.offOpacity);
        list.add(aura);

        // ------------------------------------------------------------ HUD
        Mod hud = new Mod("hud", "HUD", "hud", "hud",
                () -> Config.get().hud.enabled, v -> Config.get().hud.enabled = v,
                () -> { Config.get().hud = new Config.Hud(); State.recompute(); });
        add(hud, "hud.background", "Panel Background", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.background, v -> Config.get().hud.background = (Boolean) v, d.hud.background);
        add(hud, "hud.scale", "HUD Scale", "x", Type.SLIDER, 0.75f, 1.5f, 0.05f, null, null,
                () -> Config.get().hud.scale, v -> Config.get().hud.scale = (Float) v, d.hud.scale);
        add(hud, "hud.fps", "FPS Counter", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.fps, v -> Config.get().hud.fps = (Boolean) v, d.hud.fps);
        add(hud, "hud.cpsLeft", "CPS Left", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.cpsLeft, v -> Config.get().hud.cpsLeft = (Boolean) v, d.hud.cpsLeft);
        add(hud, "hud.cpsRight", "CPS Right", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.cpsRight, v -> Config.get().hud.cpsRight = (Boolean) v, d.hud.cpsRight);
        add(hud, "hud.keystrokes", "Keystrokes", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.keystrokes, v -> Config.get().hud.keystrokes = (Boolean) v, d.hud.keystrokes);
        add(hud, "hud.ping", "Ping", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.ping, v -> Config.get().hud.ping = (Boolean) v, d.hud.ping);
        add(hud, "hud.coords", "Coordinates", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.coords, v -> Config.get().hud.coords = (Boolean) v, d.hud.coords);
        add(hud, "hud.direction", "Direction", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.direction, v -> Config.get().hud.direction = (Boolean) v, d.hud.direction);
        add(hud, "hud.biome", "Biome", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.biome, v -> Config.get().hud.biome = (Boolean) v, d.hud.biome);
        add(hud, "hud.clock", "Clock", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.clock, v -> Config.get().hud.clock = (Boolean) v, d.hud.clock);
        add(hud, "hud.session", "Session Timer", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.session, v -> Config.get().hud.session = (Boolean) v, d.hud.session);
        add(hud, "hud.memory", "Memory", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.memory, v -> Config.get().hud.memory = (Boolean) v, d.hud.memory);
        add(hud, "hud.server", "Server", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.server, v -> Config.get().hud.server = (Boolean) v, d.hud.server);
        add(hud, "hud.armor", "Armor Status", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.armor, v -> Config.get().hud.armor = (Boolean) v, d.hud.armor);
        add(hud, "hud.potions", "Potion Effects", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.potions, v -> Config.get().hud.potions = (Boolean) v, d.hud.potions);
        add(hud, "hud.item", "Item Counter", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.item, v -> Config.get().hud.item = (Boolean) v, d.hud.item);
        add(hud, "hud.combo", "Combo", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.combo, v -> Config.get().hud.combo = (Boolean) v, d.hud.combo);
        add(hud, "hud.reach", "Reach Display", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.reach, v -> Config.get().hud.reach = (Boolean) v, d.hud.reach);
        addAction(hud, "hud.editor", "Open HUD Editor", () -> HudEditorScreen.openNow());
        list.add(hud);

        // ------------------------------------------------------------ Sky
        Mod sky = new Mod("sky", "Sky", "visual", "sky",
                () -> Config.get().sky.enabled, v -> Config.get().sky.enabled = v,
                () -> { Config.get().sky = new Config.Sky(); State.recompute(); });
        add(sky, "sky.top", "Zenith Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().sky.topColor, v -> Config.get().sky.topColor = (Integer) v, d.sky.topColor);
        add(sky, "sky.horizon", "Horizon Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().sky.horizonColor, v -> Config.get().sky.horizonColor = (Integer) v, d.sky.horizonColor);
        add(sky, "sky.blend", "Horizon Blend", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().sky.horizonBlend, v -> Config.get().sky.horizonBlend = (Float) v, d.sky.horizonBlend);
        add(sky, "sky.starDensity", "Star Density", "x", Type.SLIDER, 0, 3, 0.1f, null, null,
                () -> Config.get().sky.starDensity, v -> Config.get().sky.starDensity = (Float) v, d.sky.starDensity);
        add(sky, "sky.starColor", "Star Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().sky.starColor, v -> Config.get().sky.starColor = (Integer) v, d.sky.starColor);
        add(sky, "sky.starVaried", "Varied Star Colors", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.starVaried, v -> Config.get().sky.starVaried = (Boolean) v, d.sky.starVaried);
        add(sky, "sky.aurora", "Aurora", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().sky.aurora, v -> Config.get().sky.aurora = (Float) v, d.sky.aurora);
        add(sky, "sky.sunScale", "Sun Size", "x", Type.SLIDER, 0.5f, 2.5f, 0.05f, null, null,
                () -> Config.get().sky.sunScale, v -> Config.get().sky.sunScale = (Float) v, d.sky.sunScale);
        add(sky, "sky.moonScale", "Moon Size", "x", Type.SLIDER, 0.5f, 2.5f, 0.05f, null, null,
                () -> Config.get().sky.moonScale, v -> Config.get().sky.moonScale = (Float) v, d.sky.moonScale);
        add(sky, "sky.timeOverride", "Visual Time Lock", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.timeOverride, v -> Config.get().sky.timeOverride = (Boolean) v, d.sky.timeOverride);
        add(sky, "sky.timeOfDay", "Time of Day", "", Type.SLIDER, 0, 1, 0.01f, null, null,
                () -> Config.get().sky.timeOfDay, v -> Config.get().sky.timeOfDay = (Float) v, d.sky.timeOfDay);
        add(sky, "sky.sunsetColor", "Sunset Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().sky.sunsetColor, v -> Config.get().sky.sunsetColor = (Integer) v, d.sky.sunsetColor);
        add(sky, "sky.sunsetStrength", "Sunset Strength", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().sky.sunsetStrength, v -> Config.get().sky.sunsetStrength = (Float) v, d.sky.sunsetStrength);
        add(sky, "sky.milkyWay", "Milky Way & Constellations", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.milkyWay, v -> Config.get().sky.milkyWay = (Boolean) v, d.sky.milkyWay);
        add(sky, "sky.twinkle", "Twinkling Stars", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.twinkle, v -> Config.get().sky.twinkle = (Boolean) v, d.sky.twinkle);
        add(sky, "sky.shootingStars", "Shooting Stars", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.shootingStars, v -> Config.get().sky.shootingStars = (Boolean) v, d.sky.shootingStars);
        add(sky, "sky.meteorShowers", "Meteor Showers", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.meteorShowers, v -> Config.get().sky.meteorShowers = (Boolean) v, d.sky.meteorShowers);
        add(sky, "sky.moonLock", "Moon Phase Lock", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.moonLock, v -> Config.get().sky.moonLock = (Boolean) v, d.sky.moonLock);
        add(sky, "sky.moonPhase", "Moon Phase", "", Type.CHOICE, 0, 7, 1,
                new String[]{"full", "waning_gibbous", "third_quarter", "waning_crescent", "new", "waxing_crescent", "first_quarter", "waxing_gibbous"},
                new String[]{"Full", "Waning Gib.", "Third Qtr", "Waning Cres.", "New", "Waxing Cres.", "First Qtr", "Waxing Gib."},
                () -> (float) Config.get().sky.moonPhase, v -> Config.get().sky.moonPhase = Math.round((Float) v), (float) d.sky.moonPhase);
        list.add(sky);

        // ------------------------------------------------------------ View Model
        Mod vm = new Mod("viewmodel", "View Model", "visual", "hand",
                () -> Config.get().viewModel.enabled, v -> Config.get().viewModel.enabled = v,
                () -> { Config.get().viewModel = new Config.ViewModel(); State.recompute(); });
        add(vm, "vm.mainX", "Main Hand X", "", Type.SLIDER, -1.5f, 1.5f, 0.02f, null, null,
                () -> Config.get().viewModel.mainX, v -> Config.get().viewModel.mainX = (Float) v, d.viewModel.mainX);
        add(vm, "vm.mainY", "Main Hand Y", "", Type.SLIDER, -1.5f, 1.5f, 0.02f, null, null,
                () -> Config.get().viewModel.mainY, v -> Config.get().viewModel.mainY = (Float) v, d.viewModel.mainY);
        add(vm, "vm.mainZ", "Main Hand Z", "", Type.SLIDER, -1.5f, 1.5f, 0.02f, null, null,
                () -> Config.get().viewModel.mainZ, v -> Config.get().viewModel.mainZ = (Float) v, d.viewModel.mainZ);
        add(vm, "vm.mainRotX", "Main Hand Pitch", "\u00b0", Type.SLIDER, -90, 90, 1, null, null,
                () -> Config.get().viewModel.mainRotX, v -> Config.get().viewModel.mainRotX = (Float) v, d.viewModel.mainRotX);
        add(vm, "vm.mainRotY", "Main Hand Yaw", "\u00b0", Type.SLIDER, -90, 90, 1, null, null,
                () -> Config.get().viewModel.mainRotY, v -> Config.get().viewModel.mainRotY = (Float) v, d.viewModel.mainRotY);
        add(vm, "vm.mainRotZ", "Main Hand Roll", "\u00b0", Type.SLIDER, -90, 90, 1, null, null,
                () -> Config.get().viewModel.mainRotZ, v -> Config.get().viewModel.mainRotZ = (Float) v, d.viewModel.mainRotZ);
        add(vm, "vm.mainScale", "Main Hand Scale", "x", Type.SLIDER, 0.4f, 2.0f, 0.02f, null, null,
                () -> Config.get().viewModel.mainScale, v -> Config.get().viewModel.mainScale = (Float) v, d.viewModel.mainScale);
        add(vm, "vm.offX", "Off Hand X", "", Type.SLIDER, -1.5f, 1.5f, 0.02f, null, null,
                () -> Config.get().viewModel.offX, v -> Config.get().viewModel.offX = (Float) v, d.viewModel.offX);
        add(vm, "vm.offY", "Off Hand Y", "", Type.SLIDER, -1.5f, 1.5f, 0.02f, null, null,
                () -> Config.get().viewModel.offY, v -> Config.get().viewModel.offY = (Float) v, d.viewModel.offY);
        add(vm, "vm.offZ", "Off Hand Z", "", Type.SLIDER, -1.5f, 1.5f, 0.02f, null, null,
                () -> Config.get().viewModel.offZ, v -> Config.get().viewModel.offZ = (Float) v, d.viewModel.offZ);
        add(vm, "vm.offRotX", "Off Hand Pitch", "\u00b0", Type.SLIDER, -90, 90, 1, null, null,
                () -> Config.get().viewModel.offRotX, v -> Config.get().viewModel.offRotX = (Float) v, d.viewModel.offRotX);
        add(vm, "vm.offRotY", "Off Hand Yaw", "\u00b0", Type.SLIDER, -90, 90, 1, null, null,
                () -> Config.get().viewModel.offRotY, v -> Config.get().viewModel.offRotY = (Float) v, d.viewModel.offRotY);
        add(vm, "vm.offRotZ", "Off Hand Roll", "\u00b0", Type.SLIDER, -90, 90, 1, null, null,
                () -> Config.get().viewModel.offRotZ, v -> Config.get().viewModel.offRotZ = (Float) v, d.viewModel.offRotZ);
        add(vm, "vm.offScale", "Off Hand Scale", "x", Type.SLIDER, 0.4f, 2.0f, 0.02f, null, null,
                () -> Config.get().viewModel.offScale, v -> Config.get().viewModel.offScale = (Float) v, d.viewModel.offScale);
        add(vm, "vm.swingSpeed", "Swing Speed", "x", Type.SLIDER, 0.5f, 3.0f, 0.05f, null, null,
                () -> Config.get().viewModel.swingSpeed, v -> Config.get().viewModel.swingSpeed = (Float) v, d.viewModel.swingSpeed);
        add(vm, "vm.swingStyle", "Swing Style", "", Type.CHOICE, 0, 3, 1,
                new String[]{"classic", "slash", "spin", "reverse"}, new String[]{"Classic", "Slash", "Spin", "Reverse"},
                () -> (float) Config.get().viewModel.swingStyle, v -> Config.get().viewModel.swingStyle = Math.round((Float) v), (float) d.viewModel.swingStyle);
        add(vm, "vm.reduceEquip", "Reduce Equip Animation", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().viewModel.reduceEquip, v -> Config.get().viewModel.reduceEquip = (Boolean) v, d.viewModel.reduceEquip);
        add(vm, "vm.reduceEat", "Reduce Eat Animation", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().viewModel.reduceEat, v -> Config.get().viewModel.reduceEat = (Boolean) v, d.viewModel.reduceEat);
        list.add(vm);

        // ------------------------------------------------------------ Fog
        Mod fog = new Mod("fog", "Fog", "visual", "fog",
                () -> Config.get().fog.enabled, v -> Config.get().fog.enabled = v,
                () -> { Config.get().fog = new Config.Fog(); State.recompute(); });
        add(fog, "fog.color", "Fog Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().fog.color, v -> Config.get().fog.color = (Integer) v, d.fog.color);
        add(fog, "fog.strength", "Color Strength", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().fog.strength, v -> Config.get().fog.strength = (Float) v, d.fog.strength);
        add(fog, "fog.start", "Fog Start", " blocks", Type.SLIDER, 0, 256, 1, null, null,
                () -> Config.get().fog.start, v -> Config.get().fog.start = (Float) v, d.fog.start);
        add(fog, "fog.end", "Fog End", " blocks", Type.SLIDER, 8, 512, 1, null, null,
                () -> Config.get().fog.end, v -> Config.get().fog.end = (Float) v, d.fog.end);
        add(fog, "fog.heightEnabled", "Height Fog", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().fog.heightEnabled, v -> Config.get().fog.heightEnabled = (Boolean) v, d.fog.heightEnabled);
        add(fog, "fog.heightColor", "Height Fog Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().fog.heightColor, v -> Config.get().fog.heightColor = (Integer) v, d.fog.heightColor);
        add(fog, "fog.height", "Height Fog Level", " blocks", Type.SLIDER, -64, 320, 1, null, null,
                () -> Config.get().fog.height, v -> Config.get().fog.height = (Float) v, d.fog.height);
        add(fog, "fog.heightStrength", "Height Fog Strength", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().fog.heightStrength, v -> Config.get().fog.heightStrength = (Float) v, d.fog.heightStrength);
        list.add(fog);

        // ------------------------------------------------------------ Target
        Mod target = new Mod("target", "Outline & Crosshair", "visual", "target",
                () -> {
                    Config.Target t = Config.get().target;
                    return t.outlineEnabled || t.crosshairEnabled || t.hitEnabled;
                },
                v -> {
                    Config.Target t = Config.get().target;
                    t.outlineEnabled = v;
                    t.crosshairEnabled = v;
                    t.hitEnabled = v;
                },
                () -> { Config.get().target = new Config.Target(); State.recompute(); });
        add(target, "target.crosshairEnabled", "Custom Crosshair", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().target.crosshairEnabled, v -> Config.get().target.crosshairEnabled = (Boolean) v, d.target.crosshairEnabled);
        add(target, "target.crosshairStyle", "Crosshair Style", "", Type.CHOICE, 0, 4, 1,
                new String[]{"cross", "dot", "circle", "crossdot", "x"}, new String[]{"Cross", "Dot", "Circle", "Cross + Dot", "X"},
                () -> (float) Config.get().target.crosshairStyle, v -> Config.get().target.crosshairStyle = Math.round((Float) v), (float) d.target.crosshairStyle);
        add(target, "target.crosshairColor", "Crosshair Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().target.crosshairColor, v -> Config.get().target.crosshairColor = (Integer) v, d.target.crosshairColor);
        add(target, "target.crosshairSize", "Crosshair Size", "px", Type.SLIDER, 4, 24, 1, null, null,
                () -> Config.get().target.crosshairSize, v -> Config.get().target.crosshairSize = (Float) v, d.target.crosshairSize);
        add(target, "target.crosshairGap", "Crosshair Gap", "px", Type.SLIDER, 0, 8, 1, null, null,
                () -> Config.get().target.crosshairGap, v -> Config.get().target.crosshairGap = (Float) v, d.target.crosshairGap);
        add(target, "target.crosshairThickness", "Crosshair Thickness", "px", Type.SLIDER, 1, 4, 1, null, null,
                () -> Config.get().target.crosshairThickness, v -> Config.get().target.crosshairThickness = (Float) v, d.target.crosshairThickness);
        add(target, "target.crosshairOutline", "Crosshair Outline", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().target.crosshairOutline, v -> Config.get().target.crosshairOutline = (Boolean) v, d.target.crosshairOutline);
        add(target, "target.outlineEnabled", "Custom Block Outline", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().target.outlineEnabled, v -> Config.get().target.outlineEnabled = (Boolean) v, d.target.outlineEnabled);
        add(target, "target.outlineColor", "Outline Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().target.outlineColor, v -> Config.get().target.outlineColor = (Integer) v, d.target.outlineColor);
        add(target, "target.outlineWidth", "Outline Width", "px", Type.SLIDER, 1, 10, 0.5f, null, null,
                () -> Config.get().target.outlineWidth, v -> Config.get().target.outlineWidth = (Float) v, d.target.outlineWidth);
        add(target, "target.hitEnabled", "Hit Particles", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().target.hitEnabled, v -> Config.get().target.hitEnabled = (Boolean) v, d.target.hitEnabled);
        add(target, "target.hitColor", "Hit Particle Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().target.hitColor, v -> Config.get().target.hitColor = (Integer) v, d.target.hitColor);
        add(target, "target.hitCount", "Hit Particle Count", "", Type.SLIDER, 3, 24, 1, null, null,
                () -> (float) Config.get().target.hitCount, v -> Config.get().target.hitCount = Math.round((Float) v), (float) d.target.hitCount);
        add(target, "target.hitSize", "Hit Particle Size", "x", Type.SLIDER, 0.3f, 2.0f, 0.05f, null, null,
                () -> Config.get().target.hitSize, v -> Config.get().target.hitSize = (Float) v, d.target.hitSize);
        list.add(target);

        // ------------------------------------------------------------ Effects
        Mod fx = new Mod("effects", "Effects", "visual", "fx",
                () -> {
                    Config.Effects e = Config.get().effects;
                    return e.trailsEnabled || e.ambientEnabled || e.gradeEnabled || e.biomeEnabled;
                },
                v -> {
                    Config.Effects e = Config.get().effects;
                    e.trailsEnabled = v;
                    e.ambientEnabled = v;
                    e.gradeEnabled = v;
                    e.biomeEnabled = v;
                },
                () -> { Config.get().effects = new Config.Effects(); State.recompute(); });
        add(fx, "fx.trailsEnabled", "Motion Trails", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().effects.trailsEnabled, v -> Config.get().effects.trailsEnabled = (Boolean) v, d.effects.trailsEnabled);
        add(fx, "fx.trailColor", "Trail Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().effects.trailColor, v -> Config.get().effects.trailColor = (Integer) v, d.effects.trailColor);
        add(fx, "fx.trailIntensity", "Trail Intensity", "x", Type.SLIDER, 0.2f, 3.0f, 0.1f, null, null,
                () -> Config.get().effects.trailIntensity, v -> Config.get().effects.trailIntensity = (Float) v, d.effects.trailIntensity);
        add(fx, "fx.ambientEnabled", "Ambient Particles", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().effects.ambientEnabled, v -> Config.get().effects.ambientEnabled = (Boolean) v, d.effects.ambientEnabled);
        add(fx, "fx.ambientColor", "Ambient Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().effects.ambientColor, v -> Config.get().effects.ambientColor = (Integer) v, d.effects.ambientColor);
        add(fx, "fx.ambientDensity", "Ambient Density", "x", Type.SLIDER, 0.2f, 3.0f, 0.1f, null, null,
                () -> Config.get().effects.ambientDensity, v -> Config.get().effects.ambientDensity = (Float) v, d.effects.ambientDensity);
        add(fx, "fx.gradeEnabled", "Color Grading", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().effects.gradeEnabled, v -> Config.get().effects.gradeEnabled = (Boolean) v, d.effects.gradeEnabled);
        add(fx, "fx.gradeTint", "Grade Tint", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().effects.gradeTint, v -> Config.get().effects.gradeTint = (Integer) v, d.effects.gradeTint);
        add(fx, "fx.gradeStrength", "Grade Strength", "%", Type.SLIDER, 0, 0.6f, 0.01f, null, null,
                () -> Config.get().effects.gradeStrength, v -> Config.get().effects.gradeStrength = (Float) v, d.effects.gradeStrength);
        add(fx, "fx.gradeVignette", "Vignette", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().effects.gradeVignette, v -> Config.get().effects.gradeVignette = (Float) v, d.effects.gradeVignette);
        add(fx, "fx.biomeEnabled", "Biome Particles", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().effects.biomeEnabled, v -> Config.get().effects.biomeEnabled = (Boolean) v, d.effects.biomeEnabled);
        add(fx, "fx.biomeType", "Particle Type", "", Type.CHOICE, 0, 4, 1,
                new String[]{"petals", "leaves", "snow", "fireflies", "dust"}, new String[]{"Petals", "Leaves", "Snow", "Fireflies", "Dust"},
                () -> (float) Config.get().effects.biomeType, v -> Config.get().effects.biomeType = Math.round((Float) v), (float) d.effects.biomeType);
        add(fx, "fx.biomeDensity", "Particle Density", "x", Type.SLIDER, 0.2f, 3.0f, 0.1f, null, null,
                () -> Config.get().effects.biomeDensity, v -> Config.get().effects.biomeDensity = (Float) v, d.effects.biomeDensity);
        list.add(fx);

        // ------------------------------------------------------------ Item Physics
        Mod physics = new Mod("itemPhysics", "Item Physics", "visual", "cube",
                () -> Config.get().itemPhysics.enabled, v -> Config.get().itemPhysics.enabled = v,
                () -> { Config.get().itemPhysics = new Config.ItemPhysics(); State.recompute(); });
        add(physics, "itemPhysics.hold", "Rest Still", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().itemPhysics.enabled, v -> Config.get().itemPhysics.enabled = (Boolean) v, d.itemPhysics.enabled);
        list.add(physics);

        // ------------------------------------------------------------ Chat
        Mod chat = new Mod("chat", "Chat", "visual", "chat",
                () -> Config.get().chat.enabled, v -> Config.get().chat.enabled = v,
                () -> { Config.get().chat = new Config.Chat(); State.recompute(); });
        add(chat, "chat.colorEnabled", "Custom Text Color", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().chat.colorEnabled, v -> Config.get().chat.colorEnabled = (Boolean) v, d.chat.colorEnabled);
        add(chat, "chat.color", "Text Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().chat.color, v -> Config.get().chat.color = (Integer) v, d.chat.color);
        add(chat, "chat.scale", "Chat Scale", "x", Type.SLIDER, 0.5f, 1.5f, 0.05f, null, null,
                () -> Config.get().chat.scale, v -> Config.get().chat.scale = (Float) v, d.chat.scale);
        list.add(chat);

        // ------------------------------------------------------------ Scoreboard & Boss Bars
        Mod overlay = new Mod("overlay", "Scoreboard & Boss Bars", "visual", "board",
                () -> Config.get().overlay.enabled, v -> Config.get().overlay.enabled = v,
                () -> { Config.get().overlay = new Config.Overlay(); State.recompute(); });
        add(overlay, "overlay.scoreboardHide", "Hide Scoreboard", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().overlay.scoreboardHide, v -> Config.get().overlay.scoreboardHide = (Boolean) v, d.overlay.scoreboardHide);
        add(overlay, "overlay.bossHide", "Hide Boss Bars", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().overlay.bossHide, v -> Config.get().overlay.bossHide = (Boolean) v, d.overlay.bossHide);
        add(overlay, "overlay.bossScale", "Boss Bar Scale", "x", Type.SLIDER, 0.5f, 1.5f, 0.05f, null, null,
                () -> Config.get().overlay.bossScale, v -> Config.get().overlay.bossScale = (Float) v, d.overlay.bossScale);
        list.add(overlay);

        // ------------------------------------------------------------ Name Tags
        Mod tags = new Mod("nameTags", "Name Tags", "visual", "tag",
                () -> Config.get().nameTags.enabled, v -> Config.get().nameTags.enabled = v,
                () -> { Config.get().nameTags = new Config.NameTags(); State.recompute(); });
        add(tags, "nameTags.hide", "Hide Name Tags", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().nameTags.hide, v -> Config.get().nameTags.hide = (Boolean) v, d.nameTags.hide);
        add(tags, "nameTags.colorEnabled", "Custom Color", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().nameTags.colorEnabled, v -> Config.get().nameTags.colorEnabled = (Boolean) v, d.nameTags.colorEnabled);
        add(tags, "nameTags.color", "Name Tag Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().nameTags.color, v -> Config.get().nameTags.color = (Integer) v, d.nameTags.color);
        list.add(tags);

        // ------------------------------------------------------------ Hurt Cam
        Mod hurt = new Mod("hurtCam", "Hurt Cam", "visual", "hurt",
                () -> Config.get().hurtCam.enabled, v -> Config.get().hurtCam.enabled = v,
                () -> { Config.get().hurtCam = new Config.HurtCam(); State.recompute(); });
        add(hurt, "hurtCam.enabled", "Remove Hurt Tilt", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hurtCam.enabled, v -> Config.get().hurtCam.enabled = (Boolean) v, d.hurtCam.enabled);
        list.add(hurt);

        // ------------------------------------------------------------ Time & Weather
        Mod tw = new Mod("timeWeather", "Time & Weather", "visual", "clock",
                () -> Config.get().timeWeather.enabled, v -> Config.get().timeWeather.enabled = v,
                () -> { Config.get().timeWeather = new Config.TimeWeather(); Config.get().sky.timeOverride = false; State.recompute(); });
        add(tw, "tw.timeOverride", "Time Lock", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.timeOverride, v -> Config.get().sky.timeOverride = (Boolean) v, d.sky.timeOverride);
        add(tw, "tw.timeOfDay", "Time of Day", "", Type.SLIDER, 0, 1, 0.01f, null, null,
                () -> Config.get().sky.timeOfDay, v -> Config.get().sky.timeOfDay = (Float) v, d.sky.timeOfDay);
        add(tw, "tw.weather", "Weather", "", Type.CHOICE, 0, 3, 1,
                new String[]{"vanilla", "clear", "rain", "thunder"}, new String[]{"Vanilla", "Clear", "Rain", "Thunder"},
                () -> (float) Config.get().timeWeather.weather, v -> Config.get().timeWeather.weather = Math.round((Float) v), (float) d.timeWeather.weather);
        list.add(tw);

        // ------------------------------------------------------------ Zoom
        Mod zoom = new Mod("zoom", "Zoom", "utility", "zoom",
                () -> Config.get().utility.zoomEnabled, v -> Config.get().utility.zoomEnabled = v,
                () -> { Config.get().utility.zoomEnabled = true; Config.get().effects.zoomFov = new Config.Effects().zoomFov; Config.get().effects.zoomEase = new Config.Effects().zoomEase; State.recompute(); });
        add(zoom, "zoom.fov", "Zoom FOV", "x", Type.SLIDER, 0.1f, 0.9f, 0.05f, null, null,
                () -> Config.get().effects.zoomFov, v -> Config.get().effects.zoomFov = (Float) v, d.effects.zoomFov);
        add(zoom, "zoom.ease", "Zoom Smoothing", "", Type.SLIDER, 0.05f, 0.6f, 0.01f, null, null,
                () -> Config.get().effects.zoomEase, v -> Config.get().effects.zoomEase = (Float) v, d.effects.zoomEase);
        list.add(zoom);

        // ------------------------------------------------------------ Sprint & Sneak
        Mod move = new Mod("move", "Sprint & Sneak", "utility", "move",
                () -> Config.get().utility.enabled, v -> Config.get().utility.enabled = v,
                () -> { Config.get().utility.enabled = false; Config.get().utility.toggleSprint = false; Config.get().utility.toggleSneak = false; State.recompute(); });
        add(move, "move.toggleSprint", "Sprint Toggle", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().utility.toggleSprint, v -> Config.get().utility.toggleSprint = (Boolean) v, d.utility.toggleSprint);
        add(move, "move.toggleSneak", "Sneak Toggle", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().utility.toggleSneak, v -> Config.get().utility.toggleSneak = (Boolean) v, d.utility.toggleSneak);
        list.add(move);

        // ------------------------------------------------------------ Screenshots
        Mod shots = new Mod("screenshots", "Screenshots", "utility", "camera",
                () -> Config.get().utility.screenshotHelper, v -> Config.get().utility.screenshotHelper = v,
                () -> { Config.get().utility.screenshotHelper = true; State.recompute(); });
        addAction(shots, "shots.open", "Open Screenshots Folder", Screenshots::openFolder);
        addAction(shots, "shots.copy", "Copy Last Screenshot Path", Screenshots::copyLast);
        list.add(shots);

        return list;
    }

    private static void add(Mod mod, String id, String label, String suffix, Type type, float min, float max, float step,
                            String[] options, String[] optionLabels, Supplier<Object> getter, Consumer<Object> setter, Object def) {
        mod.settings.add(new Setting(id, label, suffix, type, min, max, step, options, optionLabels, getter, setter, def, null));
    }

    private static void addAction(Mod mod, String id, String label, Runnable action) {
        mod.settings.add(new Setting(id, label, "", Type.ACTION, 0, 0, 0, null, null, () -> "", v -> {}, "", action));
    }
}
