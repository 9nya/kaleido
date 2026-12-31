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
        if (State.biomeParticles) tickBiome(level, player);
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

    private static float biomeAccum;

    /** Client-side biome particles around the player: petals, leaves, snow, fireflies or dust. */
    private static void tickBiome(ClientLevel level, LocalPlayer player) {
        biomeAccum += 0.9f * State.biomeParticlesDensity;
        int n = Math.min(4, (int) biomeAccum);
        biomeAccum -= (int) biomeAccum;
        int type = State.biomeParticlesType;
        for (int i = 0; i < n; i++) {
            double ang = RANDOM.nextDouble() * Math.PI * 2.0;
            double dist = 2.0 + RANDOM.nextDouble() * 9.0;
            double x = player.getX() + Math.cos(ang) * dist;
            double z = player.getZ() + Math.sin(ang) * dist;
            double y = player.getY() + (RANDOM.nextDouble() - 0.25) * 5.0;
            double jx = (RANDOM.nextDouble() - 0.5);
            double jz = (RANDOM.nextDouble() - 0.5);
            switch (type) {
                case 0 -> // petals: pink, slow fall, soft drift
                        level.addParticle(new DustParticleOptions(RANDOM.nextBoolean() ? 0xF7A8C8 : 0xFBD0E0, 0.9f + RANDOM.nextFloat() * 0.3f),
                                x, y + 2.5, z, jx * 0.06, -0.035 - RANDOM.nextDouble() * 0.03, jz * 0.06);
                case 1 -> // leaves: orange / brown, faster tumble
                        level.addParticle(new DustParticleOptions(RANDOM.nextBoolean() ? 0xD9822B : 0xB5651D, 1.0f + RANDOM.nextFloat() * 0.3f),
                                x, y + 3.0, z, jx * 0.12, -0.05 - RANDOM.nextDouble() * 0.04, jz * 0.12);
                case 2 -> // snow: white, slow and calm
                        level.addParticle(new DustParticleOptions(0xF2F7FF, 0.7f + RANDOM.nextFloat() * 0.2f),
                                x, y + 3.0, z, jx * 0.03, -0.04 - RANDOM.nextDouble() * 0.03, jz * 0.03);
                case 3 -> // fireflies: warm yellow-green motes low around the player, drifting up
                        level.addParticle(new DustParticleOptions(RANDOM.nextBoolean() ? 0xE8F26B : 0xB8F05A, 0.5f + RANDOM.nextFloat() * 0.15f),
                                x, player.getY() + RANDOM.nextDouble() * 2.2, z, jx * 0.05, 0.01 + RANDOM.nextDouble() * 0.02, jz * 0.05);
                default -> // dust: pale tan motes
                        level.addParticle(new DustParticleOptions(RANDOM.nextBoolean() ? 0xD8C7A8 : 0xC9B48F, 0.75f + RANDOM.nextFloat() * 0.2f),
                                x, y + 2.5, z, jx * 0.08, (RANDOM.nextDouble() - 0.3) * 0.02, jz * 0.08);
            }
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
