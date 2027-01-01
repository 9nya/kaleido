package dev.kaleido.render;

import dev.kaleido.State;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//? if <26.2 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniforms;
import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if >=26.2 && <26.3 {
/*import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniforms;
import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if >=26.3 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.RenderPipelines;
//?}

// Extra sky layers: bright twinkling stars, a Milky Way band, small constellations, shooting stars
// and rare meteor showers. Static stars are one vertex buffer; meteors reuse a small unit quad
// buffer with per-meteor transforms. The buffers are closed on resource reload and the star
// buffer is rebuilt when the twinkle / Milky Way toggles change.
public final class SkyLayers {
    private SkyLayers() {}

    private static final Logger LOGGER = LoggerFactory.getLogger("kaleido");

    private static GpuBuffer buffer;
    private static int indexCount;
    private static GpuBuffer coolBuffer;
    private static int coolCount;
    private static GpuBuffer warmBuffer;
    private static int warmCount;
    private static boolean failed;
    private static boolean built;
    private static boolean builtTwinkle;
    private static boolean builtMilky;
    private static boolean needsRebuild;

    private static GpuBuffer streakBuffer;
    private static boolean streakFailed;

    // Meteor state (render thread only).
    private static final int MAX_METEORS = 12;
    private static final float[] mX = new float[MAX_METEORS], mY = new float[MAX_METEORS], mZ = new float[MAX_METEORS];
    private static final float[] mDX = new float[MAX_METEORS], mDY = new float[MAX_METEORS], mDZ = new float[MAX_METEORS];
    private static final float[] mAge = new float[MAX_METEORS], mLife = new float[MAX_METEORS], mSpeed = new float[MAX_METEORS];
    private static final float[] mLength = new float[MAX_METEORS], mWidth = new float[MAX_METEORS];
    private static final float[] mBright = new float[MAX_METEORS], mAlpha = new float[MAX_METEORS];
    private static final RandomSource METEOR_RAND = RandomSource.create();
    private static int activeMeteors;
    private static boolean meteorInit;
    private static long nextMeteorAt, nextShowerAt, showerUntil, lastMeteorMs;

    static {
        Arrays.fill(mAge, -1.0f);
    }

    // Stick-figure star patterns on a -6..6 grid (x, y pairs).
    private static final int[][] PATTERNS = {
        {-4, 2, -2, 1, 0, 0, 2, 2, 4, 3},
        {-4, -2, -3, 2, -1, 0, 1, 1, 3, -1, 4, -3},
        {0, 5, 0, 2, -2, 0, 2, 0, 0, -3, -1, -5},
        {-4, 0, -1, 1, 2, 0, 4, -2},
        {-3, 4, 0, 1, 3, 4, 1, -1, 0, -4},
        {-5, -1, -2, 1, 1, 0, 4, 2, 2, -2, -1, -3},
        {-2, 5, 2, 4, 0, 0, -1, -4, 3, -4},
        {-4, -3, -3, 0, 0, 2, 3, 1, 4, -2, 1, -4}
    };

    /** Closes the GPU buffers (resource reload). The next tick rebuilds them. */
    public static void invalidate() {
        releaseStatic();
        closeStreak();
        built = false;
        needsRebuild = true;
        clearMeteors();
        meteorInit = false;
        nextShowerAt = 0L;
        lastMeteorMs = 0L;
    }

    /** Called from State.recompute when a setting changes. Only sets a flag; safe on any thread. */
    public static void settingsChanged() {
        if (!built || builtTwinkle != State.skyTwinkle || builtMilky != State.skyMilkyWay) needsRebuild = true;
    }

    /** Client tick: applies a pending toggle change or resource reload outside the render pass. */
    public static void tick() {
        if (!needsRebuild) return;
        needsRebuild = false;
        releaseStatic();
        built = true;
        builtTwinkle = State.skyTwinkle;
        builtMilky = State.skyMilkyWay;
        if ((builtTwinkle || builtMilky) && !failed && State.skyActive) {
            ensureStatic();
        }
    }

    private static void releaseStatic() {
        if (buffer != null) {
            try {
                buffer.close();
            } catch (Throwable ignored) {
                // the device may already be shut down
            }
            buffer = null;
        }
        if (coolBuffer != null) {
            try {
                coolBuffer.close();
            } catch (Throwable ignored) {
                // the device may already be shut down
            }
            coolBuffer = null;
        }
        if (warmBuffer != null) {
            try {
                warmBuffer.close();
            } catch (Throwable ignored) {
                // the device may already be shut down
            }
            warmBuffer = null;
        }
        indexCount = 0;
        coolCount = 0;
        warmCount = 0;
    }

    // Star colour: 0 = neutral (Milky Way, constellations), 1 = cool blue-white, 2 = warm gold.
    private static Vector4f starColor(int kind, float alpha) {
        int c = State.skyStarColor;
        float r = ((c >> 16) & 0xFF) / 255.0f;
        float g = ((c >> 8) & 0xFF) / 255.0f;
        float b = (c & 0xFF) / 255.0f;
        if (State.skyStarVaried) {
            if (kind == 1) {
                r *= 0.68f;
                g *= 0.86f;
            } else if (kind == 2) {
                r *= 1.0f;
                g *= 0.74f;
                b *= 0.48f;
            }
        }
        float m = Math.max(r, Math.max(g, b));
        if (m > 0.001f) {
            r /= m;
            g /= m;
            b /= m;
        }
        return new Vector4f(alpha * r, alpha * g, alpha * b, alpha);
    }

    private static void closeStreak() {
        if (streakBuffer != null) {
            try {
                streakBuffer.close();
            } catch (Throwable ignored) {
                // the device may already be shut down
            }
            streakBuffer = null;
        }
    }

    /**
     * Syncs the static star buffer with the current toggles, builds it if needed and returns the
     * draw alpha. Returns 0 when the static layers should not be drawn.
     */
    private static float prepareStatic(float base) {
        boolean twinkleOn = State.skyTwinkle;
        boolean milkyOn = State.skyMilkyWay;
        if (!built || builtTwinkle != twinkleOn || builtMilky != milkyOn) {
            releaseStatic();
            built = true;
            builtTwinkle = twinkleOn;
            builtMilky = milkyOn;
        }
        if (!twinkleOn && !milkyOn) return 0.0f;
        ensureStatic();
        boolean mainOk = buffer != null && indexCount > 0;
        boolean twinkleOk = (coolBuffer != null && coolCount > 0) || (warmBuffer != null && warmCount > 0);
        if (!mainOk && !twinkleOk) return 0.0f;
        if (base <= 0.02f) return 0.0f;
        float alpha = base;
        if (twinkleOn) {
            float t = (float) ((System.currentTimeMillis() % 60000L) / 1000.0);
            alpha *= 0.62f + 0.38f * Mth.sin(t * 2.1f + Mth.sin(t * 0.73f) * 1.7f);
        }
        return alpha <= 0.01f ? 0.0f : alpha;
    }

    private static void ensureStatic() {
        if (buffer != null || failed) return;
        try {
            build();
        } catch (Throwable t) {
            failed = true;
            releaseStatic();
            LOGGER.warn("Kaleido sky layers disabled: {}", t.toString());
        }
    }

    private static void ensureStreak() {
        if (streakBuffer != null || streakFailed) return;
        try {
            buildStreak();
        } catch (Throwable t) {
            streakFailed = true;
            closeStreak();
            clearMeteors();
            LOGGER.warn("Kaleido sky shooting stars disabled: {}", t.toString());
        }
    }

    // ------------------------------------------------------------------ meteors

    private static void clearMeteors() {
        Arrays.fill(mAge, -1.0f);
        Arrays.fill(mAlpha, 0.0f);
        activeMeteors = 0;
    }

    private static void updateMeteors(float base) {
        long now = System.currentTimeMillis();
        long elapsed = lastMeteorMs == 0L ? 16L : now - lastMeteorMs;
        lastMeteorMs = now;
        float dt = Math.min(0.1f, Math.max(0.0f, elapsed / 1000.0f));
        if (!State.skyShootingStars || base <= 0.05f) {
            clearMeteors();
            meteorInit = false;
            return;
        }
        if (!meteorInit) {
            meteorInit = true;
            nextMeteorAt = now + 1500L + METEOR_RAND.nextInt(4500);
            if (nextShowerAt == 0L) nextShowerAt = now + 180000L + METEOR_RAND.nextInt(240000);
        }
        activeMeteors = 0;
        for (int i = 0; i < MAX_METEORS; i++) {
            if (mAge[i] < 0.0f) continue;
            mAge[i] += dt;
            if (mAge[i] >= mLife[i]) {
                mAge[i] = -1.0f;
                mAlpha[i] = 0.0f;
                continue;
            }
            float k = mAge[i] / mLife[i];
            mAlpha[i] = mBright[i] * base * Mth.sin(k * (float) Math.PI);
            if (mAlpha[i] > 0.01f) activeMeteors++;
        }
        if (State.skyMeteorShowers) {
            if (now >= nextShowerAt) {
                showerUntil = now + 14000L + METEOR_RAND.nextInt(10000);
                nextShowerAt = showerUntil + 180000L + METEOR_RAND.nextInt(300000);
                LOGGER.info("Kaleido sky layers: meteor shower started");
            }
            if (now < showerUntil && now >= nextMeteorAt) {
                spawnMeteor(true);
                nextMeteorAt = now + 140L + METEOR_RAND.nextInt(260);
            }
        }
        if (now >= nextMeteorAt) {
            spawnMeteor(false);
            nextMeteorAt = now + 2600L + METEOR_RAND.nextInt(6500);
        }
        if (activeMeteors > 0) ensureStreak();
        if (streakBuffer == null) activeMeteors = 0;
    }

    private static void spawnMeteor(boolean shower) {
        int slot = -1;
        for (int i = 0; i < MAX_METEORS; i++) {
            if (mAge[i] < 0.0f) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return;
        float[] p = randomSkyDir();
        float[] ref = Math.abs(p[1]) < 0.85f ? new float[] {0.0f, 1.0f, 0.0f} : new float[] {1.0f, 0.0f, 0.0f};
        float[] t1 = norm(cross(p, ref));
        float[] t2 = cross(p, t1);
        float ang = METEOR_RAND.nextFloat() * 6.2831855f;
        float ca = Mth.cos(ang);
        float sa = Mth.sin(ang);
        float tx = t1[0] * ca + t2[0] * sa;
        float ty = t1[1] * ca + t2[1] * sa;
        float tz = t1[2] * ca + t2[2] * sa;
        if (ty > 0.0f) {
            // meteors fall down
            tx = -tx;
            ty = -ty;
            tz = -tz;
        }
        mX[slot] = p[0];
        mY[slot] = p[1];
        mZ[slot] = p[2];
        mDX[slot] = tx;
        mDY[slot] = ty;
        mDZ[slot] = tz;
        mAge[slot] = 0.0f;
        mLife[slot] = shower ? 0.7f + METEOR_RAND.nextFloat() * 0.7f : 0.45f + METEOR_RAND.nextFloat() * 0.55f;
        mSpeed[slot] = shower ? 0.55f + METEOR_RAND.nextFloat() * 0.45f : 0.4f + METEOR_RAND.nextFloat() * 0.45f;
        mLength[slot] = (shower ? 9.0f : 7.0f) + METEOR_RAND.nextFloat() * 5.0f;
        mWidth[slot] = 0.38f + METEOR_RAND.nextFloat() * 0.22f;
        mBright[slot] = (shower ? 1.0f : 0.9f) + METEOR_RAND.nextFloat() * 0.4f;
        mAlpha[slot] = 0.0f;
    }

    private static float[] randomSkyDir() {
        for (int i = 0; i < 32; i++) {
            float x = METEOR_RAND.nextFloat() * 2.0f - 1.0f;
            float y = METEOR_RAND.nextFloat() * 2.0f - 1.0f;
            float z = METEOR_RAND.nextFloat() * 2.0f - 1.0f;
            float l = x * x + y * y + z * z;
            if (l > 0.1f && l <= 1.0f) {
                float[] d = norm(x, y, z);
                if (d[1] > -0.1f) return d;
            }
        }
        return norm(0.3f, 0.6f, 0.74f);
    }

    /** Places the unit quad along the meteor's path: X = length, Y = width, origin on the sky sphere. */
    private static void fillMeteorMatrix(int i, Matrix4f out) {
        float d = mSpeed[i] * mAge[i];
        float ux = mX[i] + mDX[i] * d;
        float uy = mY[i] + mDY[i] * d;
        float uz = mZ[i] + mDZ[i] * d;
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (l < 1.0e-4f) l = 1.0f;
        ux /= l;
        uy /= l;
        uz /= l;
        // tangent along the path at the current point
        float dot = mDX[i] * ux + mDY[i] * uy + mDZ[i] * uz;
        float tx = mDX[i] - ux * dot;
        float ty = mDY[i] - uy * dot;
        float tz = mDZ[i] - uz * dot;
        float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl < 1.0e-4f) {
            tx = 1.0f;
            ty = 0.0f;
            tz = 0.0f;
            tl = 1.0f;
        }
        tx /= tl;
        ty /= tl;
        tz /= tl;
        // side vector, right-handed with the outward normal
        float sx = uy * tz - uz * ty;
        float sy = uz * tx - ux * tz;
        float sz = ux * ty - uy * tx;
        float hl = mLength[i] * 0.5f;
        float hw = mWidth[i] * 0.5f;
        float r = 99.6f;
        out.set(
                tx * hl, ty * hl, tz * hl, 0.0f,
                sx * hw, sy * hw, sz * hw, 0.0f,
                ux, uy, uz, 0.0f,
                ux * r, uy * r, uz * r, 1.0f);
    }

    // ------------------------------------------------------------------ draw

    //? if <26.2 {
    /*public static void draw(PoseStack pose, float starBrightness) {
        float base = Mth.clamp(starBrightness, 0.0f, 1.6f);
        float alpha = prepareStatic(base);
        updateMeteors(base);
        if (alpha <= 0.0f && activeMeteors <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.getMainRenderTarget();
        if (target == null) return;
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.mul(pose.last().pose());
        try {
            DynamicUniforms uniforms = RenderSystem.getDynamicUniforms();
            GpuBufferSlice mainSlice = null, coolSlice = null, warmSlice = null;
            if (alpha > 0.0f) {
                if (buffer != null && indexCount > 0) {
                    mainSlice = uniforms.writeTransform(stack, starColor(0, alpha), new Vector3f(), new Matrix4f());
                }
                if (coolBuffer != null && coolCount > 0) {
                    coolSlice = uniforms.writeTransform(stack, starColor(1, alpha), new Vector3f(), new Matrix4f());
                }
                if (warmBuffer != null && warmCount > 0) {
                    warmSlice = uniforms.writeTransform(stack, starColor(2, alpha), new Vector3f(), new Matrix4f());
                }
            }
            GpuBufferSlice[] meteorSlices = activeMeteors > 0 && streakBuffer != null ? uniformMeteors(uniforms, stack) : null;
            if (mainSlice == null && coolSlice == null && warmSlice == null && meteorSlices == null) return;
            RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Kaleido sky layers", target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty());
            try (pass) {
                pass.setPipeline(RenderPipelines.STARS);
                RenderSystem.bindDefaultUniforms(pass);
                RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
                if (mainSlice != null) {
                    pass.setUniform("DynamicTransforms", mainSlice);
                    pass.setVertexBuffer(0, buffer);
                    pass.setIndexBuffer(quads.getBuffer(indexCount), quads.type());
                    pass.drawIndexed(0, 0, indexCount, 1);
                }
                if (coolSlice != null) {
                    pass.setUniform("DynamicTransforms", coolSlice);
                    pass.setVertexBuffer(0, coolBuffer);
                    pass.setIndexBuffer(quads.getBuffer(coolCount), quads.type());
                    pass.drawIndexed(0, 0, coolCount, 1);
                }
                if (warmSlice != null) {
                    pass.setUniform("DynamicTransforms", warmSlice);
                    pass.setVertexBuffer(0, warmBuffer);
                    pass.setIndexBuffer(quads.getBuffer(warmCount), quads.type());
                    pass.drawIndexed(0, 0, warmCount, 1);
                }
                if (meteorSlices != null) {
                    pass.setVertexBuffer(0, streakBuffer);
                    pass.setIndexBuffer(quads.getBuffer(6), quads.type());
                    for (GpuBufferSlice slice : meteorSlices) {
                        pass.setUniform("DynamicTransforms", slice);
                        pass.drawIndexed(0, 0, 6, 1);
                    }
                }
            }
        } finally {
            stack.popMatrix();
        }
    }

    // Writes the dynamic transform of every active meteor before the render pass opens.
    private static GpuBufferSlice[] uniformMeteors(DynamicUniforms uniforms, Matrix4fStack stack) {
        GpuBufferSlice[] slices = new GpuBufferSlice[MAX_METEORS];
        int n = 0;
        Matrix4f model = new Matrix4f();
        Matrix4f mv = new Matrix4f();
        Vector4f color = new Vector4f();
        Vector3f zero = new Vector3f();
        Matrix4f identity = new Matrix4f();
        for (int i = 0; i < MAX_METEORS; i++) {
            if (mAge[i] < 0.0f || mAlpha[i] <= 0.01f) continue;
            fillMeteorMatrix(i, model);
            mv.set(stack).mul(model);
            color.set(mAlpha[i], mAlpha[i], mAlpha[i], mAlpha[i]);
            slices[n++] = uniforms.writeTransform(mv, color, zero, identity);
        }
        return n == 0 ? null : Arrays.copyOf(slices, n);
    }
    *///?}
    //? if >=26.2 && <26.3 {
    /*public static void draw(PoseStack pose, float starBrightness) {
        float base = Mth.clamp(starBrightness, 0.0f, 1.6f);
        float alpha = prepareStatic(base);
        updateMeteors(base);
        if (alpha <= 0.0f && activeMeteors <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.gameRenderer.mainRenderTarget();
        if (target == null) return;
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.mul(pose.last().pose());
        try {
            DynamicUniforms uniforms = RenderSystem.getDynamicUniforms();
            GpuBufferSlice mainSlice = null, coolSlice = null, warmSlice = null;
            if (alpha > 0.0f) {
                if (buffer != null && indexCount > 0) {
                    mainSlice = uniforms.writeTransform(stack, starColor(0, alpha), new Vector3f(), new Matrix4f());
                }
                if (coolBuffer != null && coolCount > 0) {
                    coolSlice = uniforms.writeTransform(stack, starColor(1, alpha), new Vector3f(), new Matrix4f());
                }
                if (warmBuffer != null && warmCount > 0) {
                    warmSlice = uniforms.writeTransform(stack, starColor(2, alpha), new Vector3f(), new Matrix4f());
                }
            }
            GpuBufferSlice[] meteorSlices = activeMeteors > 0 && streakBuffer != null ? uniformMeteors(uniforms, stack) : null;
            if (mainSlice == null && coolSlice == null && warmSlice == null && meteorSlices == null) return;
            RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Kaleido sky layers", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty());
            try (pass) {
                pass.setPipeline(RenderPipelines.STARS);
                RenderSystem.bindDefaultUniforms(pass);
                RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                if (mainSlice != null) {
                    pass.setUniform("DynamicTransforms", mainSlice);
                    pass.setVertexBuffer(0, buffer.slice());
                    pass.setIndexBuffer(quads.getBuffer(indexCount), quads.type());
                    pass.drawIndexed(indexCount, 1, 0, 0, 0);
                }
                if (coolSlice != null) {
                    pass.setUniform("DynamicTransforms", coolSlice);
                    pass.setVertexBuffer(0, coolBuffer.slice());
                    pass.setIndexBuffer(quads.getBuffer(coolCount), quads.type());
                    pass.drawIndexed(coolCount, 1, 0, 0, 0);
                }
                if (warmSlice != null) {
                    pass.setUniform("DynamicTransforms", warmSlice);
                    pass.setVertexBuffer(0, warmBuffer.slice());
                    pass.setIndexBuffer(quads.getBuffer(warmCount), quads.type());
                    pass.drawIndexed(warmCount, 1, 0, 0, 0);
                }
                if (meteorSlices != null) {
                    pass.setVertexBuffer(0, streakBuffer.slice());
                    pass.setIndexBuffer(quads.getBuffer(6), quads.type());
                    for (GpuBufferSlice slice : meteorSlices) {
                        pass.setUniform("DynamicTransforms", slice);
                        pass.drawIndexed(6, 1, 0, 0, 0);
                    }
                }
            }
        } finally {
            stack.popMatrix();
        }
    }

    // Writes the dynamic transform of every active meteor before the render pass opens.
    private static GpuBufferSlice[] uniformMeteors(DynamicUniforms uniforms, Matrix4fStack stack) {
        GpuBufferSlice[] slices = new GpuBufferSlice[MAX_METEORS];
        int n = 0;
        Matrix4f model = new Matrix4f();
        Matrix4f mv = new Matrix4f();
        Vector4f color = new Vector4f();
        Vector3f zero = new Vector3f();
        Matrix4f identity = new Matrix4f();
        for (int i = 0; i < MAX_METEORS; i++) {
            if (mAge[i] < 0.0f || mAlpha[i] <= 0.01f) continue;
            fillMeteorMatrix(i, model);
            mv.set(stack).mul(model);
            color.set(mAlpha[i], mAlpha[i], mAlpha[i], mAlpha[i]);
            slices[n++] = uniforms.writeTransform(mv, color, zero, identity);
        }
        return n == 0 ? null : Arrays.copyOf(slices, n);
    }
    *///?}
    //? if >=26.3 {
    /** Draws into the open sky pass, right after the vanilla stars. */
    public static void draw(RenderPass pass, PoseStack pose, float starBrightness) {
        float base = Mth.clamp(starBrightness, 0.0f, 1.6f);
        float alpha = prepareStatic(base);
        updateMeteors(base);
        if (alpha <= 0.0f && activeMeteors <= 0) return;
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.mul(pose.last().pose());
        try {
            DynamicGpuData uniforms = RenderSystem.getDynamicUniforms();
            pass.pushDebugGroup(() -> "Kaleido sky layers");
            try {
                pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.STARS));
                RenderSystem.bindDefaultUniforms(pass);
                RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                if (alpha > 0.0f) {
                    Matrix4f mv = new Matrix4f(stack);
                    if (buffer != null && indexCount > 0) {
                        pass.setUniform("DynamicTransforms", uniforms.writeTransform(mv, starColor(0, alpha)));
                        pass.setVertexBuffer(0, buffer.slice());
                        pass.setIndexBuffer(quads.getBuffer(indexCount), quads.type());
                        pass.drawIndexed(indexCount, 1, 0, 0, 0);
                    }
                    if (coolBuffer != null && coolCount > 0) {
                        pass.setUniform("DynamicTransforms", uniforms.writeTransform(mv, starColor(1, alpha)));
                        pass.setVertexBuffer(0, coolBuffer.slice());
                        pass.setIndexBuffer(quads.getBuffer(coolCount), quads.type());
                        pass.drawIndexed(coolCount, 1, 0, 0, 0);
                    }
                    if (warmBuffer != null && warmCount > 0) {
                        pass.setUniform("DynamicTransforms", uniforms.writeTransform(mv, starColor(2, alpha)));
                        pass.setVertexBuffer(0, warmBuffer.slice());
                        pass.setIndexBuffer(quads.getBuffer(warmCount), quads.type());
                        pass.drawIndexed(warmCount, 1, 0, 0, 0);
                    }
                }
                if (activeMeteors > 0 && streakBuffer != null) {
                    Matrix4f model = new Matrix4f();
                    Matrix4f mv = new Matrix4f();
                    Vector4f color = new Vector4f();
                    pass.setVertexBuffer(0, streakBuffer.slice());
                    pass.setIndexBuffer(quads.getBuffer(6), quads.type());
                    for (int i = 0; i < MAX_METEORS; i++) {
                        if (mAge[i] < 0.0f || mAlpha[i] <= 0.01f) continue;
                        fillMeteorMatrix(i, model);
                        mv.set(stack).mul(model);
                        color.set(mAlpha[i], mAlpha[i], mAlpha[i], mAlpha[i]);
                        GpuBufferSlice slice = uniforms.writeTransform(mv, color);
                        pass.setUniform("DynamicTransforms", slice);
                        pass.drawIndexed(6, 1, 0, 0, 0);
                    }
                }
            } finally {
                pass.popDebugGroup();
            }
        } finally {
            stack.popMatrix();
        }
    }
    //?}

    // ------------------------------------------------------------------ build

    private static BufferBuilder newBuilder(ByteBufferBuilder bytes) {
        //? if <26.2 {
        /*return new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        *///?} else {
        return new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
        //?}
    }

    private static void build() {
        RandomSource rand = RandomSource.create(0x4B414C45L);
        int stride = DefaultVertexFormat.POSITION.getVertexSize() * 4;
        ByteBufferBuilder mainBytes = ByteBufferBuilder.exactlySized(800 * stride);
        ByteBufferBuilder coolBytes = ByteBufferBuilder.exactlySized(45 * stride);
        ByteBufferBuilder warmBytes = ByteBufferBuilder.exactlySized(45 * stride);
        BufferBuilder mainBb = newBuilder(mainBytes);
        BufferBuilder coolBb = newBuilder(coolBytes);
        BufferBuilder warmBb = newBuilder(warmBytes);
        int mainQuads = 0, coolQuads = 0, warmQuads = 0;

        if (State.skyTwinkle) {
            for (int i = 0; i < 90; i++) {
                float[] dir = randomDir(rand);
                float size = 0.55f + rand.nextFloat() * 0.55f;
                if ((i & 1) == 0) {
                    coolQuads += addStar(coolBb, dir, 99.2f, size);
                } else {
                    warmQuads += addStar(warmBb, dir, 99.2f, size);
                }
            }
        }
        if (State.skyMilkyWay) {
            float[] n = norm(0.42f, 0.84f, 0.34f);
            float[] u = norm(cross(n, 0.0f, 0.0f, 1.0f));
            float[] v = cross(n, u);
            for (int i = 0; i < 700; i++) {
                float th = rand.nextFloat() * 6.2831855f;
                float g = (rand.nextFloat() + rand.nextFloat() - 1.0f) * 0.15f;
                float c = Mth.cos(th);
                float s = Mth.sin(th);
                float x = u[0] * c + v[0] * s + n[0] * g;
                float y = u[1] * c + v[1] * s + n[1] * g;
                float z = u[2] * c + v[2] * s + n[2] * g;
                mainQuads += addStar(mainBb, norm(x, y, z), 99.0f, 0.20f + rand.nextFloat() * 0.30f);
            }
            for (int c = 0; c < PATTERNS.length; c++) {
                float[] centre = randomDir(rand);
                float[] ref = Math.abs(centre[1]) < 0.9f ? new float[] {0.0f, 1.0f, 0.0f} : new float[] {1.0f, 0.0f, 0.0f};
                float[] t1 = norm(cross(centre, ref));
                float[] t2 = cross(centre, t1);
                int[] pts = PATTERNS[c];
                for (int k = 0; k < pts.length; k += 2) {
                    float ox = pts[k] / 6.0f * 0.11f;
                    float oy = pts[k + 1] / 6.0f * 0.11f;
                    float x = centre[0] + t1[0] * ox + t2[0] * oy;
                    float y = centre[1] + t1[1] * ox + t2[1] * oy;
                    float z = centre[2] + t1[2] * ox + t2[2] * oy;
                    mainQuads += addStar(mainBb, norm(x, y, z), 99.4f, 0.75f + rand.nextFloat() * 0.45f);
                }
            }
        }

        if (mainQuads + coolQuads + warmQuads <= 0) {
            failed = true;
            mainBytes.close();
            coolBytes.close();
            warmBytes.close();
            return;
        }
        try {
            if (mainQuads > 0) {
                MeshData mesh = mainBb.buildOrThrow();
                try {
                    indexCount = mesh.drawState().indexCount();
                    if (indexCount > 0) buffer = RenderSystem.getDevice().createBuffer(() -> "Kaleido sky layers", 40, mesh.vertexBuffer());
                } finally {
                    mesh.close();
                }
            }
            if (coolQuads > 0) {
                MeshData mesh = coolBb.buildOrThrow();
                try {
                    coolCount = mesh.drawState().indexCount();
                    if (coolCount > 0) coolBuffer = RenderSystem.getDevice().createBuffer(() -> "Kaleido sky cool stars", 40, mesh.vertexBuffer());
                } finally {
                    mesh.close();
                }
            }
            if (warmQuads > 0) {
                MeshData mesh = warmBb.buildOrThrow();
                try {
                    warmCount = mesh.drawState().indexCount();
                    if (warmCount > 0) warmBuffer = RenderSystem.getDevice().createBuffer(() -> "Kaleido sky warm stars", 40, mesh.vertexBuffer());
                } finally {
                    mesh.close();
                }
            }
            int totalIndices = indexCount + coolCount + warmCount;
            if (totalIndices <= 0) {
                failed = true;
                return;
            }
            LOGGER.info("Kaleido sky layers built: {} quads, {} indices", totalIndices / 6, totalIndices);
        } finally {
            mainBytes.close();
            coolBytes.close();
            warmBytes.close();
        }
    }

    private static void buildStreak() {
        ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(4 * DefaultVertexFormat.POSITION.getVertexSize());
        BufferBuilder bb = newBuilder(bytes);
        bb.addVertex(-1.0f, -1.0f, 0.0f);
        bb.addVertex(1.0f, -1.0f, 0.0f);
        bb.addVertex(1.0f, 1.0f, 0.0f);
        bb.addVertex(-1.0f, 1.0f, 0.0f);
        MeshData mesh = bb.buildOrThrow();
        try {
            if (mesh.drawState().indexCount() != 6) throw new IllegalStateException("streak quad index count " + mesh.drawState().indexCount());
            streakBuffer = RenderSystem.getDevice().createBuffer(() -> "Kaleido sky streaks", 40, mesh.vertexBuffer());
        } finally {
            mesh.close();
            bytes.close();
        }
    }

    private static int addStar(BufferBuilder bb, float[] d, float r, float size) {
        float[] ref = Math.abs(d[1]) < 0.9f ? new float[] {0.0f, 1.0f, 0.0f} : new float[] {1.0f, 0.0f, 0.0f};
        float[] a = norm(cross(d, ref));
        float[] b = cross(d, a);
        float cx = d[0] * r, cy = d[1] * r, cz = d[2] * r;
        float ax = a[0] * size, ay = a[1] * size, az = a[2] * size;
        float bx = b[0] * size, by = b[1] * size, bz = b[2] * size;
        bb.addVertex(cx - ax - bx, cy - ay - by, cz - az - bz);
        bb.addVertex(cx + ax - bx, cy + ay - by, cz + az - bz);
        bb.addVertex(cx + ax + bx, cy + ay + by, cz + az + bz);
        bb.addVertex(cx - ax + bx, cy - ay + by, cz - az + bz);
        return 1;
    }

    private static float[] randomDir(RandomSource rand) {
        for (int i = 0; i < 32; i++) {
            float x = rand.nextFloat() * 2.0f - 1.0f;
            float y = rand.nextFloat() * 2.0f - 1.0f;
            float z = rand.nextFloat() * 2.0f - 1.0f;
            float l = x * x + y * y + z * z;
            if (l > 0.05f && l <= 1.0f) return norm(x, y, z);
        }
        return new float[] {0.0f, 1.0f, 0.0f};
    }

    private static float[] norm(float x, float y, float z) {
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        if (l < 1.0e-5f) return new float[] {0.0f, 1.0f, 0.0f};
        return new float[] {x / l, y / l, z / l};
    }

    private static float[] norm(float[] v) {
        return norm(v[0], v[1], v[2]);
    }

    private static float[] cross(float[] a, float b0, float b1, float b2) {
        return new float[] {a[1] * b2 - a[2] * b1, a[2] * b0 - a[0] * b2, a[0] * b1 - a[1] * b0};
    }

    private static float[] cross(float[] a, float[] b) {
        return cross(a, b[0], b[1], b[2]);
    }
}
