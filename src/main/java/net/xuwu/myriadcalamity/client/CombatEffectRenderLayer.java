package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** Preserves the original position/color path and adapts the same quads for active shader packs. */
public final class CombatEffectRenderLayer implements VertexConsumer {
    private static final int FULL_BRIGHT = LightCoordsUtil.FULL_BRIGHT;
    private static final PoseStack IDENTITY = new PoseStack();

    private static final class Layers {
        static final RenderType ORIGINAL = RenderTypes.debugQuads();
        // Vanilla's dragonRays uses core/rendertype_lightning with SRC_ALPHA, ONE blending,
        // no depth write, and MAIN_TARGET output, matching 1.21.1's scene-bound additive pass.
        static final RenderType ADDITIVE = RenderTypes.dragonRays();
        // Shader loaders recognize the beacon pass as fullbright. It preserves the low alpha
        // values used by soft glow and fog, which the emissive entity pass can cut away.
        static final RenderType SHADERS = RenderTypes.beaconBeam(
            MyriadCalamity.id("textures/effect/combat_quad.png"), true);
        static final RenderType SHADERS_ADDITIVE = RenderTypes.eyes(
            MyriadCalamity.id("textures/effect/combat_quad.png"));
    }

    private final VertexConsumer output;
    private final boolean overlay;
    private final int light;
    private final boolean cull;
    private final float[] positions = new float[12];
    private final int[] colors = new int[4];
    private int corner;

    private CombatEffectRenderLayer(VertexConsumer output, boolean overlay, int light, boolean cull) {
        this.output = output;
        this.overlay = overlay;
        this.light = light;
        this.cull = cull;
    }

    static RenderType type(ShaderPackSupport.Pass pass) {
        return pass == ShaderPackSupport.Pass.COLOR ? Layers.SHADERS : Layers.ORIGINAL;
    }

    static VertexConsumer adapt(VertexConsumer output, ShaderPackSupport.Pass pass) {
        return pass == ShaderPackSupport.Pass.COLOR
            ? new CombatEffectRenderLayer(output, false, FULL_BRIGHT, true) : output;
    }

    static VertexConsumer translucent(CombatGeometry buffers) {
        return buffers.quads();
    }

    static VertexConsumer translucent(CombatGeometry buffers, int light) {
        QuadBuffer quadBuffer = new QuadBuffer();
        boolean shaders = ShaderPackSupport.active();
        RenderType renderType = shaders ? Layers.SHADERS : Layers.ORIGINAL;
        buffers.mesh(IDENTITY, renderType, (stack, vertices) -> {
            if (quadBuffer.isEmpty()) return;
            VertexConsumer target = shaders
                ? new CombatEffectRenderLayer(vertices, false, light, true) : vertices;
            quadBuffer.drawQuads(stack.last(), target);
        });
        return quadBuffer;
    }

    /** Records an ordered pass on CombatGeometry.meshes so it submits strictly after earlier meshes. */
    static VertexConsumer emissive(CombatGeometry buffers) {
        return translucent(buffers, FULL_BRIGHT);
    }

    static VertexConsumer additive(CombatGeometry buffers) {
        QuadBuffer quadBuffer = new QuadBuffer();
        boolean shaders = ShaderPackSupport.active();
        RenderType renderType = shaders ? Layers.SHADERS_ADDITIVE : Layers.ADDITIVE;
        buffers.mesh(IDENTITY, renderType, (stack, vertices) -> {
            if (quadBuffer.isEmpty()) return;
            if (shaders) {
                quadBuffer.drawQuads(stack.last(), new CombatEffectRenderLayer(vertices, true, FULL_BRIGHT, true));
            } else {
                quadBuffer.drawDoubleSidedTriangles(stack.last(), vertices);
            }
        });
        return quadBuffer;
    }

    @Override public VertexConsumer addVertex(float x, float y, float z) {
        int index = corner * 3;
        positions[index] = x;
        positions[index + 1] = y;
        positions[index + 2] = z;
        return this;
    }

    @Override public VertexConsumer setColor(int argb) {
        colors[corner++] = argb;
        if (corner == 4) {
            writeQuad();
            corner = 0;
        }
        return this;
    }

    @Override public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return setColor(alpha << 24 | red << 16 | green << 8 | blue);
    }

    private void writeQuad() {
        float ax = positions[3] - positions[0], ay = positions[4] - positions[1], az = positions[5] - positions[2];
        float bx = positions[6] - positions[0], by = positions[7] - positions[1], bz = positions[8] - positions[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1E-8F && Float.isFinite(length)) {
            nx /= length;
            ny /= length;
            nz /= length;
        } else {
            nx = 0;
            ny = 1;
            nz = 0;
        }
        // The emissive and beacon layers cull back faces. Send both windings for effects visible from either side.
        writeFace(0, 1, nx, ny, nz);
        if (cull) writeFace(3, -1, -nx, -ny, -nz);
    }

    private void writeFace(int first, int step, float nx, float ny, float nz) {
        for (int i = 0; i < 4; i++) {
            int corner = first + step * i;
            int at = corner * 3;
            float u = corner == 1 || corner == 2 ? 1 : 0;
            float v = corner >= 2 ? 1 : 0;
            VertexConsumer vertex = output.addVertex(positions[at], positions[at + 1], positions[at + 2])
                .setColor(colors[corner]).setUv(u, v);
            if (overlay) vertex.setOverlay(OverlayTexture.NO_OVERLAY);
            vertex.setLight(light).setNormal(nx, ny, nz);
        }
    }

    @Override public VertexConsumer setUv(float u, float v) { return this; }
    @Override public VertexConsumer setUv1(int u, int v) { return this; }
    @Override public VertexConsumer setUv2(int u, int v) { return this; }
    @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    @Override public VertexConsumer setLineWidth(float width) { return this; }

    private static final class QuadBuffer implements VertexConsumer {
        private final FloatArrayList positions = new FloatArrayList();
        private final IntArrayList colors = new IntArrayList();

        boolean isEmpty() { return colors.isEmpty(); }

        @Override public VertexConsumer addVertex(float x, float y, float z) {
            positions.add(x);
            positions.add(y);
            positions.add(z);
            return this;
        }

        @Override public VertexConsumer setColor(int color) {
            colors.add(color);
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }

        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }

        void drawQuads(PoseStack.Pose pose, VertexConsumer vertices) {
            for (int i = 0; i < colors.size(); i++) {
                int at = i * 3;
                vertices.addVertex(pose, positions.getFloat(at), positions.getFloat(at + 1), positions.getFloat(at + 2))
                    .setColor(colors.getInt(i));
            }
        }

        void drawDoubleSidedTriangles(PoseStack.Pose pose, VertexConsumer vertices) {
            int count = colors.size() & ~3;
            for (int base = 0; base < count; base += 4) {
                emitTriangle(pose, vertices, base, base + 1, base + 2);
                emitTriangle(pose, vertices, base, base + 2, base + 3);
                emitTriangle(pose, vertices, base, base + 2, base + 1);
                emitTriangle(pose, vertices, base, base + 3, base + 2);
            }
        }

        private void emitTriangle(PoseStack.Pose pose, VertexConsumer vertices, int a, int b, int c) {
            emitVertex(pose, vertices, a);
            emitVertex(pose, vertices, b);
            emitVertex(pose, vertices, c);
        }

        private void emitVertex(PoseStack.Pose pose, VertexConsumer vertices, int index) {
            int at = index * 3;
            vertices.addVertex(pose, positions.getFloat(at), positions.getFloat(at + 1), positions.getFloat(at + 2))
                .setColor(colors.getInt(index));
        }
    }
}
