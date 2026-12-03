package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** Preserves the original position/color path and adapts the same quads for active shader packs. */
final class CombatEffectRenderLayer implements VertexConsumer {
    private static final int FULL_BRIGHT = 0x00F000F0;
    static final ResourceLocation COMBAT_QUAD = MyriadCalamity.id("textures/effect/combat_quad.png");

    private static final class Layers extends RenderStateShard {
        static final RenderType ORIGINAL = RenderType.debugQuads();
        static final RenderType TRANSLUCENT = RenderType.create(
            "myriad_calamity_combat_translucent", positionColorWithBlend(TRANSLUCENT_TRANSPARENCY), VertexFormat.Mode.QUADS,
            1536, false, true, RenderType.CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER)
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false));
        // Use vanilla's SRC_ALPHA, ONE blend while retaining both faces and the scene depth.
        static final RenderType ADDITIVE = RenderType.create(
            "myriad_calamity_combat_lightning", positionColorWithBlend(LIGHTNING_TRANSPARENCY), VertexFormat.Mode.QUADS,
            1536, false, false, RenderType.CompositeState.builder()
                .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                .setTransparencyState(LIGHTNING_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false));
        static final RenderType SHADERS = RenderType.beaconBeam(COMBAT_QUAD, true);
        static final RenderType SHADERS_TRANSLUCENT = RenderType.entityTranslucent(COMBAT_QUAD);
        static final RenderType SHADERS_ADDITIVE = RenderType.eyes(COMBAT_QUAD);

        private Layers() {
            super("myriad_calamity_combat_layers", () -> {}, () -> {});
        }

        private static VertexFormat positionColorWithBlend(TransparencyStateShard transparency) {
            // 1.20.1 shaders can override the blend state during upload. Reapply the layer's
            // state after shader setup in the immediate draw, using the vanilla vertex layout.
            return new VertexFormat(DefaultVertexFormat.POSITION_COLOR.getElementMapping()) {
                private VertexBuffer immediate;

                @Override public VertexBuffer getImmediateDrawVertexBuffer() {
                    if (immediate == null || immediate.isInvalid()) {
                        immediate = new VertexBuffer(VertexBuffer.Usage.DYNAMIC) {
                            @Override public void draw() {
                                transparency.setupRenderState();
                                super.draw();
                            }
                        };
                    }
                    return immediate;
                }
            };
        }

        static void restoreParticlesTarget() {
            PARTICLES_TARGET.setupRenderState();
        }

        static void flushShaderTranslucent(MultiBufferSource.BufferSource buffers) {
            // Keep the entity render type for shader-pack routing without letting its quads fill the depth buffer.
            COLOR_WRITE.setupRenderState();
            try {
                buffers.endBatch(SHADERS_TRANSLUCENT);
            } finally {
                COLOR_WRITE.clearRenderState();
            }
        }
    }

    private final VertexConsumer output;
    private final RenderType shaderLayer;
    private final float[] positions = new float[12];
    private final int[] colors = new int[4];
    private int corner;

    private CombatEffectRenderLayer(VertexConsumer output, RenderType shaderLayer) {
        this.output = output;
        this.shaderLayer = shaderLayer;
    }

    private static final VertexConsumer DISCARD = VertexMultiConsumer.create(new VertexConsumer[0]);

    static VertexConsumer buffer(MultiBufferSource buffers) {
        return buffer(buffers, Layers.ORIGINAL, Layers.SHADERS);
    }

    static VertexConsumer translucentBuffer(MultiBufferSource buffers) {
        return buffer(buffers, Layers.TRANSLUCENT, Layers.SHADERS_TRANSLUCENT);
    }

    static VertexConsumer additiveBuffer(MultiBufferSource buffers) {
        return buffer(buffers, Layers.ADDITIVE, Layers.SHADERS_ADDITIVE);
    }

    private static VertexConsumer buffer(MultiBufferSource buffers, RenderType renderType, RenderType shaderLayer) {
        return switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> buffers.getBuffer(renderType);
            case COLOR -> new CombatEffectRenderLayer(buffers.getBuffer(shaderLayer), shaderLayer);
            case SHADOW -> DISCARD;
        };
    }

    // AFTER_PARTICLES callers flush the additive batch before any further buffer switch.
    static void flush(MultiBufferSource.BufferSource buffers) {
        switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> {
                buffers.endBatch(Layers.ORIGINAL);
                buffers.endBatch(Layers.TRANSLUCENT);
                // Blend lightning into the scene so the Fabulous composite preserves its glow.
                if (Minecraft.useShaderTransparency()) {
                    Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
                    try {
                        buffers.endBatch(Layers.ADDITIVE);
                    } finally {
                        Layers.restoreParticlesTarget();
                    }
                } else {
                    buffers.endBatch(Layers.ADDITIVE);
                }
            }
            case COLOR -> {
                buffers.endBatch(Layers.SHADERS);
                Layers.flushShaderTranslucent(buffers);
                buffers.endBatch(Layers.SHADERS_ADDITIVE);
            }
            case SHADOW -> { }
        }
    }

    // World stages such as AFTER_CUTOUT_BLOCKS already draw into the main target.
    static void flushWorld(MultiBufferSource.BufferSource buffers) {
        switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> {
                buffers.endBatch(Layers.ORIGINAL);
                buffers.endBatch(Layers.TRANSLUCENT);
                buffers.endBatch(Layers.ADDITIVE);
            }
            case COLOR -> {
                buffers.endBatch(Layers.SHADERS);
                Layers.flushShaderTranslucent(buffers);
                buffers.endBatch(Layers.SHADERS_ADDITIVE);
            }
            case SHADOW -> { }
        }
    }

    @Override public VertexConsumer vertex(double x, double y, double z) {
        int index = corner * 3;
        positions[index] = (float)x;
        positions[index + 1] = (float)y;
        positions[index + 2] = (float)z;
        return this;
    }

    @Override public VertexConsumer color(int red, int green, int blue, int alpha) {
        colors[corner] = alpha << 24 | red << 16 | green << 8 | blue;
        return this;
    }

    @Override public void endVertex() {
        if (++corner == 4) {
            writeQuad();
            corner = 0;
        }
    }

    private void writeQuad() {
        float ax = positions[3] - positions[0], ay = positions[4] - positions[1], az = positions[5] - positions[2];
        float bx = positions[6] - positions[0], by = positions[7] - positions[1], bz = positions[8] - positions[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1E-8F && Float.isFinite(length)) {
            nx /= length;
            ny /= length;
            nz /= length;
        } else {
            nx = 0;
            ny = 1;
            nz = 0;
        }
        writeFace(0, 1, nx, ny, nz);
        // The entity translucent layer already renders both sides.
        if (shaderLayer != Layers.SHADERS_TRANSLUCENT) writeFace(3, -1, -nx, -ny, -nz);
    }

    private void writeFace(int first, int step, float nx, float ny, float nz) {
        for (int i = 0; i < 4; i++) {
            int corner = first + step * i;
            int at = corner * 3;
            float u = corner == 1 || corner == 2 ? 1 : 0;
            float v = corner >= 2 ? 1 : 0;
            int argb = colors[corner];
            if (shaderLayer == Layers.SHADERS_ADDITIVE) {
                // Eyes blends with GL_ONE for both factors. Put the fade into RGB.
                int a = (argb >>> 24) & 255;
                int r = (((argb >>> 16) & 255) * a + 127) / 255;
                int g = (((argb >>> 8) & 255) * a + 127) / 255;
                int b = ((argb & 255) * a + 127) / 255;
                argb = (a << 24) | (r << 16) | (g << 8) | b;
            }
            VertexConsumer vertex = output.vertex(positions[at], positions[at + 1], positions[at + 2])
                .color(argb).uv(u, v);
            if (shaderLayer != Layers.SHADERS) vertex.overlayCoords(OverlayTexture.NO_OVERLAY);
            int light = shaderLayer == Layers.SHADERS_TRANSLUCENT ? 0x00F00000 : FULL_BRIGHT;
            vertex.uv2(light).normal(nx, ny, nz).endVertex();
        }
    }

    @Override public VertexConsumer uv(float u, float v) { return this; }
    @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
    @Override public VertexConsumer uv2(int u, int v) { return this; }
    @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    @Override public void defaultColor(int red, int green, int blue, int alpha) {}
    @Override public void unsetDefaultColor() {}
}
