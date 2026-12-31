package dev.kaleido.render;

//? if <26.1 {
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
import dev.kaleido.State;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniforms;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

// Extra sky layers: bright twinkling stars, a Milky Way band and small constellations.
// Everything is one static vertex buffer drawn with the vanilla STARS pipeline on 1.21.11.
// 26.x uses a different render API and is handled in a later stage.
public final class SkyLayers {
    private SkyLayers() {}

    private static GpuBuffer buffer;
    private static int indexCount;
    private static boolean failed;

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

    public static void draw(PoseStack pose, float starBrightness) {
        if (failed) return;
        boolean twinkleOn = State.skyTwinkle;
        boolean milkyOn = State.skyMilkyWay;
        if (!twinkleOn && !milkyOn) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.getMainRenderTarget();
        if (target == null) return;
        ensure();
        if (buffer == null || indexCount <= 0) return;
        float base = Mth.clamp(starBrightness, 0.0f, 1.6f);
        if (base <= 0.02f) return;
        float alpha = base;
        if (twinkleOn) {
            float t = (float) ((System.currentTimeMillis() % 60000L) / 1000.0);
            alpha *= 0.62f + 0.38f * Mth.sin(t * 2.1f + Mth.sin(t * 0.73f) * 1.7f);
        }
        if (alpha <= 0.01f) return;

        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.mul(pose.last().pose());
        try {
            DynamicUniforms uniforms = RenderSystem.getDynamicUniforms();
            GpuBufferSlice slice = uniforms.writeTransform(stack, new Vector4f(alpha, alpha, alpha, alpha), new Vector3f(), new Matrix4f());
            RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Kaleido sky layers", target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty());
            try (pass) {
                pass.setPipeline(RenderPipelines.STARS);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", slice);
                pass.setVertexBuffer(0, buffer);
                RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
                pass.setIndexBuffer(quads.getBuffer(indexCount), quads.type());
                pass.drawIndexed(0, 0, indexCount, 1);
            }
        } finally {
            stack.popMatrix();
        }
    }

    private static void ensure() {
        if (buffer != null || failed) return;
        try {
            build();
        } catch (Throwable t) {
            failed = true;
            buffer = null;
            org.slf4j.LoggerFactory.getLogger("kaleido").warn("Kaleido sky layers disabled: {}", t.toString());
        }
    }

    private static void build() {
        RandomSource rand = RandomSource.create(0x4B414C45L);
        int maxQuads = 1200;
        ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(maxQuads * 4 * DefaultVertexFormat.POSITION.getVertexSize());
        BufferBuilder bb = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        int quads = 0;

        if (State.skyTwinkle) {
            for (int i = 0; i < 90; i++) {
                quads += addStar(bb, randomDir(rand), 99.2f, 0.55f + rand.nextFloat() * 0.55f);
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
                quads += addStar(bb, norm(x, y, z), 99.0f, 0.20f + rand.nextFloat() * 0.30f);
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
                    quads += addStar(bb, norm(x, y, z), 99.4f, 0.75f + rand.nextFloat() * 0.45f);
                }
            }
        }

        MeshData mesh = bb.buildOrThrow();
        try {
            indexCount = mesh.drawState().indexCount();
            if (indexCount <= 0) {
                failed = true;
                return;
            }
            buffer = RenderSystem.getDevice().createBuffer(() -> "Kaleido sky layers", 40, mesh.vertexBuffer());
            org.slf4j.LoggerFactory.getLogger("kaleido").info("Kaleido sky layers built: {} quads, {} indices", indexCount / 6, indexCount);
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
*///?}
