package dev.kaleido;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Cosmetic particle effects: motion trails, ambient particles and hit sparks.
 * Uses only vanilla dust particles, so nothing extra is registered or synced.
 */
public final class Effects {
    private Effects() {}

    private static final Random RANDOM = new Random();
    private static final Map<Integer, Vec3> LAST_POS = new HashMap<>();
    private static float ambientAccum;
    private static float trailAccum;
    private static int lastLevelId = -1;

    /** Called once per client tick. */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            LAST_POS.clear();
            return;
        }
        if (State.trailsActive) tickTrails(mc, level, player);
        if (State.ambientActive) tickAmbient(level, player);
        if (!State.trailsActive && !State.ambientActive) LAST_POS.clear();
    }

    private static void tickTrails(Minecraft mc, ClientLevel level, LocalPlayer player) {
        trailAccum += State.trailIntensity;
        int budget = 0;
        for (Player p : level.players()) {
            Vec3 prev = LAST_POS.get(p.getId());
            Vec3 now = p.position();
            LAST_POS.put(p.getId(), now);
            if (prev == null) continue;
            double dx = now.x - prev.x, dy = now.y - prev.y, dz = now.z - prev.z;
            double speed = Math.sqrt(dx * dx + dz * dz);
            if (speed < 0.16 || speed > 4.0) continue;
            if (p != player && p.distanceToSqr(player) > 48 * 48) continue;
            float scale = (0.45f + 0.35f * (float) Math.min(1.0, speed)) * Math.min(1.5f, Math.max(0.4f, State.trailIntensity));
            int color = State.trailColor & 0xFFFFFF;
            int count = (int) (1 + Math.min(2, speed * 1.5));
            for (int i = 0; i < count; i++) {
                double jx = (RANDOM.nextDouble() - 0.5) * 0.45;
                double jz = (RANDOM.nextDouble() - 0.5) * 0.45;
                double jy = 0.15 + RANDOM.nextDouble() * (p == player ? 1.3 : 1.1);
                double vx = -dx * 0.8 + (RANDOM.nextDouble() - 0.5) * 0.05;
                double vy = 0.02 + RANDOM.nextDouble() * 0.04;
                double vz = -dz * 0.8 + (RANDOM.nextDouble() - 0.5) * 0.05;
                level.addParticle(new DustParticleOptions(color, scale * (0.7f + 0.5f * RANDOM.nextFloat())),
                        prev.x + jx, prev.y + jy, prev.z + jz, vx, vy, vz);
            }
            budget++;
            if (budget > 24) break;
        }
    }

    private static void tickAmbient(ClientLevel level, LocalPlayer player) {
        ambientAccum += 0.25f * State.ambientDensity;
        int n = (int) ambientAccum;
        ambientAccum -= n;
        if (RANDOM.nextFloat() > 0.55f && n == 0) return;
        int color = State.ambientColor & 0xFFFFFF;
        for (int i = 0; i < Math.min(3, n); i++) {
            double rx = player.getX() + (RANDOM.nextDouble() - 0.5) * 18.0;
            double ry = player.getY() + (RANDOM.nextDouble() - 0.3) * 7.0;
            double rz = player.getZ() + (RANDOM.nextDouble() - 0.5) * 18.0;
            double vx = (RANDOM.nextDouble() - 0.5) * 0.02;
            double vy = 0.01 + RANDOM.nextDouble() * 0.025;
            double vz = (RANDOM.nextDouble() - 0.5) * 0.02;
            level.addParticle(new DustParticleOptions(color, 0.35f + 0.35f * RANDOM.nextFloat()), rx, ry, rz, vx, vy, vz);
        }
    }

    /** Called when the local player attacks an entity. */
    public static void hit(Entity target) {
        if (!State.hitActive) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.55, 0);
        int color = State.hitColor & 0xFFFFFF;
        int count = Math.max(1, Math.round(State.hitCount));
        for (int i = 0; i < count; i++) {
            double ox = (RANDOM.nextDouble() - 0.5) * target.getBbWidth() * 0.8;
            double oy = (RANDOM.nextDouble() - 0.5) * target.getBbHeight() * 0.6;
            double oz = (RANDOM.nextDouble() - 0.5) * target.getBbWidth() * 0.8;
            double vx = ox * 1.6 + (RANDOM.nextDouble() - 0.5) * 0.2;
            double vy = 0.08 + RANDOM.nextDouble() * 0.16 - oy * 0.4;
            double vz = oz * 1.6 + (RANDOM.nextDouble() - 0.5) * 0.2;
            level.addParticle(new DustParticleOptions(color, State.hitSize * (0.6f + 0.6f * RANDOM.nextFloat())),
                    pos.x + ox, pos.y + oy, pos.z + oz, vx, vy, vz);
        }
    }
}
