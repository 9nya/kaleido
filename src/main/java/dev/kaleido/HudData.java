package dev.kaleido;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Runtime data for the HUD widgets: clicks per second, session timer, combo and last reach. */
public final class HudData {
    private HudData() {}

    private static final long WINDOW_NANOS = 1_000_000_000L;
    private static final long[] LEFT = new long[256];
    private static final long[] RIGHT = new long[256];
    private static int leftHead, rightHead;
    private static boolean prevLeft, prevRight;

    private static long sessionStart;
    private static boolean inWorld;
    private static int combo;
    private static long lastHitNanos;
    private static float lastReach = -1f;
    private static float prevHealth;

    /** Called once per client tick from {@link KaleidoClient}. */
    public static void tick(Minecraft mc) {
        long now = System.nanoTime();
        boolean left = mc.options.keyAttack.isDown();
        boolean right = mc.options.keyUse.isDown();
        if (left && !prevLeft) {
            LEFT[leftHead] = now;
            leftHead = (leftHead + 1) % LEFT.length;
        }
        if (right && !prevRight) {
            RIGHT[rightHead] = now;
            rightHead = (rightHead + 1) % RIGHT.length;
        }
        prevLeft = left;
        prevRight = right;

        LocalPlayer p = mc.player;
        if (p != null && mc.level != null) {
            if (!inWorld) {
                inWorld = true;
                sessionStart = System.currentTimeMillis();
                combo = 0;
                lastReach = -1f;
                lastHitNanos = 0L;
                prevHealth = p.getHealth();
            }
            float hp = p.getHealth();
            if (hp < prevHealth - 0.01f) combo = 0;
            prevHealth = hp;
            if (combo > 0 && now - lastHitNanos > 3_000_000_000L) combo = 0;
        } else {
            inWorld = false;
            combo = 0;
        }
    }

    private static int count(long[] ring, long now) {
        int n = 0;
        long cutoff = now - WINDOW_NANOS;
        for (long ts : ring) {
            if (ts > cutoff) n++;
        }
        return n;
    }

    /** Clicks in the last rolling second. Rolling window, not a tick average. */
    public static int cpsLeft() {
        return count(LEFT, System.nanoTime());
    }

    public static int cpsRight() {
        return count(RIGHT, System.nanoTime());
    }

    public static boolean inWorld() {
        return inWorld;
    }

    public static long sessionSeconds() {
        if (!inWorld) return 0L;
        return Math.max(0L, (System.currentTimeMillis() - sessionStart) / 1000L);
    }

    public static int combo() {
        return combo;
    }

    /** Distance of the last hit in blocks, or a negative value when there was no hit yet. */
    public static float lastReach() {
        return lastReach;
    }

    /** Called from the attack mixin when the local player hits an entity. Display only. */
    public static void onAttack(LocalPlayer player, Entity target) {
        if (player == null || target == null) return;
        double dist = Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition()));
        lastReach = (float) dist;
        if (target instanceof LivingEntity) {
            long now = System.nanoTime();
            if (combo <= 0 || now - lastHitNanos > 3_000_000_000L) combo = 0;
            combo++;
            lastHitNanos = now;
        }
    }

    /** Resets runtime counters (used when leaving a world). */
    public static void reset() {
        inWorld = false;
        combo = 0;
        lastReach = -1f;
    }

    // ------------------------------------------------------------------ world text helpers

    public static int ping(Minecraft mc) {
        try {
            if (mc.getConnection() != null && mc.player != null) {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if (info != null) return info.getLatency();
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    public static String serverName(Minecraft mc) {
        try {
            if (mc.getConnection() != null) {
                ServerData data = mc.getConnection().getServerData();
                if (data != null && data.ip != null && !data.ip.isEmpty()) return data.ip;
            }
        } catch (Throwable ignored) {
        }
        return "Singleplayer";
    }

    public static String biomeName(Minecraft mc) {
        try {
            LocalPlayer p = mc.player;
            if (p != null && mc.level != null) {
                BlockPos pos = p.blockPosition();
                return mc.level.getBiome(pos).unwrapKey()
                        .map(key -> prettify(key.identifier().getPath()))
                        .orElse("Unknown");
            }
        } catch (Throwable ignored) {
        }
        return "Plains";
    }

    public static String prettify(String id) {
        String[] parts = id.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    public static String facingName(LocalPlayer p) {
        return switch (p.getDirection()) {
            case NORTH -> "North";
            case SOUTH -> "South";
            case WEST -> "West";
            case EAST -> "East";
            default -> "Up";
        };
    }
}
