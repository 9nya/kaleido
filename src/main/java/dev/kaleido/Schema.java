package dev.kaleido;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Declarative description of every setting. The menu builds its rows from this list,
 * so adding a setting only needs an entry here plus the matching field in {@link Config}.
 */
public final class Schema {
    private Schema() {}

    public enum Type { TOGGLE, SLIDER, COLOR, CHOICE }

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

        Setting(String id, String label, String suffix, Type type, float min, float max, float step,
                String[] options, String[] optionLabels, Supplier<Object> getter, Consumer<Object> setter, Object defaultValue) {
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
        }

        public Object value() {
            return getter.get();
        }

        public void set(Object v) {
            setter.accept(v);
            State.recompute();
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

    public static final class Category {
        public final String id;
        public final String name;
        public final String subtitle;
        public final Runnable resetAll; // resets only this category
        public final List<Setting> settings = new ArrayList<>();
        public final boolean hasHudEditor;

        Category(String id, String name, String subtitle, Runnable resetAll, boolean hasHudEditor) {
            this.id = id;
            this.name = name;
            this.subtitle = subtitle;
            this.resetAll = resetAll;
            this.hasHudEditor = hasHudEditor;
        }
    }

    private static List<Category> cached;

    public static List<Category> categories() {
        if (cached == null) cached = build();
        return cached;
    }

    private static List<Category> build() {
        Config d = new Config();
        List<Category> list = new ArrayList<>();

        // ------------------------------------------------------------ Sky
        Category sky = new Category("sky", "Sky", "Gradient sky, stars, aurora and sun/moon", () -> {
            Config c = Config.get();
            c.sky = new Config.Sky();
            State.recompute();
        }, false);
        add(sky, "sky.enabled", "Custom Sky", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().sky.enabled, v -> Config.get().sky.enabled = (Boolean) v, d.sky.enabled);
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
        list.add(sky);

        // ------------------------------------------------------------ View Model
        Category vm = new Category("viewmodel", "View Model", "Hand position, rotation, scale and swing", () -> {
            Config.get().viewModel = new Config.ViewModel();
            State.recompute();
        }, false);
        add(vm, "vm.enabled", "View Model Tweaks", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().viewModel.enabled, v -> Config.get().viewModel.enabled = (Boolean) v, d.viewModel.enabled);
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
        Category fog = new Category("fog", "Fog", "Fog color and distance (clamped to vanilla)", () -> {
            Config.get().fog = new Config.Fog();
            State.recompute();
        }, false);
        add(fog, "fog.enabled", "Custom Fog", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().fog.enabled, v -> Config.get().fog.enabled = (Boolean) v, d.fog.enabled);
        add(fog, "fog.color", "Fog Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().fog.color, v -> Config.get().fog.color = (Integer) v, d.fog.color);
        add(fog, "fog.strength", "Color Strength", "%", Type.SLIDER, 0, 1, 0.05f, null, null,
                () -> Config.get().fog.strength, v -> Config.get().fog.strength = (Float) v, d.fog.strength);
        add(fog, "fog.start", "Fog Start", " blocks", Type.SLIDER, 0, 256, 1, null, null,
                () -> Config.get().fog.start, v -> Config.get().fog.start = (Float) v, d.fog.start);
        add(fog, "fog.end", "Fog End", " blocks", Type.SLIDER, 8, 512, 1, null, null,
                () -> Config.get().fog.end, v -> Config.get().fog.end = (Float) v, d.fog.end);
        list.add(fog);

        // ------------------------------------------------------------ Target
        Category target = new Category("target", "Target", "Block outline, crosshair and hit particles", () -> {
            Config.get().target = new Config.Target();
            State.recompute();
        }, false);
        add(target, "target.outlineEnabled", "Custom Block Outline", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().target.outlineEnabled, v -> Config.get().target.outlineEnabled = (Boolean) v, d.target.outlineEnabled);
        add(target, "target.outlineColor", "Outline Color", "", Type.COLOR, 0, 0, 0, null, null,
                () -> Config.get().target.outlineColor, v -> Config.get().target.outlineColor = (Integer) v, d.target.outlineColor);
        add(target, "target.outlineWidth", "Outline Width", "px", Type.SLIDER, 1, 10, 0.5f, null, null,
                () -> Config.get().target.outlineWidth, v -> Config.get().target.outlineWidth = (Float) v, d.target.outlineWidth);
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
        Category fx = new Category("effects", "Effects", "Trails, ambient particles, color grade and zoom", () -> {
            Config.get().effects = new Config.Effects();
            State.recompute();
        }, false);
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
        add(fx, "fx.zoomFov", "Zoom FOV", "x", Type.SLIDER, 0.1f, 0.9f, 0.05f, null, null,
                () -> Config.get().effects.zoomFov, v -> Config.get().effects.zoomFov = (Float) v, d.effects.zoomFov);
        add(fx, "fx.zoomEase", "Zoom Smoothing", "", Type.SLIDER, 0.05f, 0.6f, 0.01f, null, null,
                () -> Config.get().effects.zoomEase, v -> Config.get().effects.zoomEase = (Float) v, d.effects.zoomEase);
        list.add(fx);

        // ------------------------------------------------------------ HUD
        Category hud = new Category("hud", "HUD", "Movable FPS, coordinates, armor, effects and keystrokes", () -> {
            Config c = Config.get();
            float bg = c.hud.background ? 1 : 0; // keep panel style when resetting
            c.hud = new Config.Hud();
            c.hud.background = bg > 0;
            State.recompute();
        }, true);
        add(hud, "hud.background", "Panel Background", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.background, v -> Config.get().hud.background = (Boolean) v, d.hud.background);
        add(hud, "hud.fps", "FPS Counter", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.fps, v -> Config.get().hud.fps = (Boolean) v, d.hud.fps);
        add(hud, "hud.coords", "Coordinates", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.coords, v -> Config.get().hud.coords = (Boolean) v, d.hud.coords);
        add(hud, "hud.armor", "Armor Status", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.armor, v -> Config.get().hud.armor = (Boolean) v, d.hud.armor);
        add(hud, "hud.potions", "Potion Effects", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.potions, v -> Config.get().hud.potions = (Boolean) v, d.hud.potions);
        add(hud, "hud.keystrokes", "Keystrokes", "", Type.TOGGLE, 0, 0, 0, null, null,
                () -> Config.get().hud.keystrokes, v -> Config.get().hud.keystrokes = (Boolean) v, d.hud.keystrokes);
        list.add(hud);

        return list;
    }

    private static void add(Category cat, String id, String label, String suffix, Type type, float min, float max, float step,
                            String[] options, String[] optionLabels, Supplier<Object> getter, Consumer<Object> setter, Object def) {
        cat.settings.add(new Setting(id, label, suffix, type, min, max, step, options, optionLabels, getter, setter, def));
    }
}
