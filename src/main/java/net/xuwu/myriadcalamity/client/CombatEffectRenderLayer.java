package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;

/** Preserves the original position/color path and adapts the same quads for active shader packs. */
@EventBusSubscriber(modid = MyriadCalamity.ID, value = Dist.CLIENT)
public final class CombatEffectRenderLayer implements VertexConsumer {
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final class Layers {
        static final RenderType ORIGINAL = RenderType.debugQuads();
        // debugQuads disables blending in 1.21.1. Washes and haze need real alpha blending.
        static final RenderType TRANSLUCENT = RenderType.create(
            "myriad_calamity_combat_translucent", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            1536, false, true, RenderType.CompositeState.builder()
                .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false));
        // Use vanilla's SRC_ALPHA, ONE blend directly on the scene. Its stock lightning type
        // culls back faces, writes depth and redirects to the weather target in Fabulous mode.
        static final RenderType ADDITIVE = RenderType.create(
            "myriad_calamity_combat_lightning", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            1536, false, false, RenderType.CompositeState.builder()
                .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false));
        // Shader loaders recognize the beacon pass as fullbright. It preserves the low alpha
        // values used by soft glow and fog, which the emissive entity pass can cut away.
        static final RenderType SHADERS = RenderType.beaconBeam(
            MyriadCalamity.id("textures/effect/combat_quad.png"), true);
        static final RenderType SHADERS_ADDITIVE = RenderType.eyes(MyriadCalamity.id("textures/effect/combat_quad.png"));
        static final RenderType SHADERS_TRANSLUCENT = RenderType.create(
            "myriad_calamity_combat_lit_translucent", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS,
            1536, false, true, RenderType.CompositeState.builder()
                .setShaderState(RenderStateShard.RENDERTYPE_TRANSLUCENT_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(MyriadCalamity.id("textures/effect/combat_quad.png"), false, false))
                .setLightmapState(RenderStateShard.LIGHTMAP)
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .createCompositeState(false));
    }

    private final VertexConsumer output;
    private final boolean additive;
    private final int light;
    private final boolean cull;
    private final float[] positions = new float[12];
    private final int[] colors = new int[4];
    private int corner;

    private CombatEffectRenderLayer(VertexConsumer output, boolean additive, int light, boolean cull) {
        this.output = output;
        this.additive = additive;
        this.light = light;
        this.cull = cull;
    }

    private static final VertexConsumer DISCARD = VertexMultiConsumer.create(new VertexConsumer[0]);

    @SubscribeEvent
    public static void registerRenderBuffers(RegisterRenderBuffersEvent event) {
        // Keep the shared translucent builder live while a renderer also writes additive effects.
        event.registerRenderBuffer(Layers.ADDITIVE);
        event.registerRenderBuffer(Layers.SHADERS_ADDITIVE);
    }

    static VertexConsumer buffer(MultiBufferSource buffers) {
        return buffer(buffers, Layers.ORIGINAL, false);
    }

    static VertexConsumer translucentBuffer(MultiBufferSource buffers) {
        return buffer(buffers, Layers.TRANSLUCENT, false);
    }

    static VertexConsumer translucentBuffer(MultiBufferSource buffers, int light) {
        return switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> translucentBuffer(buffers);
            case COLOR -> new CombatEffectRenderLayer(buffers.getBuffer(Layers.SHADERS_TRANSLUCENT), false, light, false);
            case SHADOW -> DISCARD;
        };
    }

    static VertexConsumer additiveBuffer(MultiBufferSource buffers) {
        return buffer(buffers, Layers.ADDITIVE, true);
    }

    private static VertexConsumer buffer(MultiBufferSource buffers, RenderType renderType, boolean additive) {
        return switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> buffers.getBuffer(renderType);
            case COLOR -> new CombatEffectRenderLayer(
                buffers.getBuffer(additive ? Layers.SHADERS_ADDITIVE : Layers.SHADERS), additive, FULL_BRIGHT, true);
            case SHADOW -> DISCARD;
        };
    }

    static void flush(MultiBufferSource.BufferSource buffers) {
        switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> {
                buffers.endBatch(Layers.ORIGINAL);
                buffers.endBatch(Layers.TRANSLUCENT);
                // AFTER_PARTICLES binds the particles target in Fabulous. Blend lightning into
                // the scene itself so the transparency composite cannot dim the sky behind it.
                if (Minecraft.useShaderTransparency()) {
                    Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
                    try {
                        buffers.endBatch(Layers.ADDITIVE);
                    } finally {
                        RenderStateShard.PARTICLES_TARGET.setupRenderState();
                    }
                } else {
                    buffers.endBatch(Layers.ADDITIVE);
                }
            }
            case COLOR -> {
                buffers.endBatch(Layers.SHADERS_TRANSLUCENT);
                buffers.endBatch(Layers.SHADERS);
                buffers.endBatch(Layers.SHADERS_ADDITIVE);
            }
            case SHADOW -> { }
        }
    }

    /** Flushes world stages with the main render target already bound. */
    static void flushWorld(MultiBufferSource.BufferSource buffers) {
        switch (ShaderPackSupport.pass()) {
            case ORIGINAL -> {
                buffers.endBatch(Layers.ORIGINAL);
                buffers.endBatch(Layers.TRANSLUCENT);
                buffers.endBatch(Layers.ADDITIVE);
            }
            case COLOR -> {
                buffers.endBatch(Layers.SHADERS_TRANSLUCENT);
                buffers.endBatch(Layers.SHADERS);
                buffers.endBatch(Layers.SHADERS_ADDITIVE);
            }
            case SHADOW -> { }
        }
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
        // The emissive layers cull back faces. The lit translucent layer draws both sides in one pass.
        writeFace(0, 1, nx, ny, nz);
        if (cull) writeFace(3, -1, -nx, -ny, -nz);
    }

    private void writeFace(int first, int step, float nx, float ny, float nz) {
        for (int i = 0; i < 4; i++) {
            int corner = first + step * i;
            int at = corner * 3;
            float u = corner == 1 || corner == 2 ? 1 : 0;
            float v = corner >= 2 ? 1 : 0;
            if (additive) {
                // The eyes layer adds RGB directly, so fold the fade into the color.
                int argb = colors[corner];
                int a = (argb >>> 24) & 255;
                int r = (((argb >>> 16) & 255) * a + 127) / 255;
                int g = (((argb >>> 8) & 255) * a + 127) / 255;
                int b = ((argb & 255) * a + 127) / 255;
                int premul = (a << 24) | (r << 16) | (g << 8) | b;
                output.addVertex(positions[at], positions[at + 1], positions[at + 2])
                    .setColor(premul).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(nx, ny, nz);
            } else {
                output.addVertex(positions[at], positions[at + 1], positions[at + 2])
                    .setColor(colors[corner]).setUv(u, v).setLight(light).setNormal(nx, ny, nz);
            }
        }
    }

    @Override public VertexConsumer setUv(float u, float v) { return this; }
    @Override public VertexConsumer setUv1(int u, int v) { return this; }
    @Override public VertexConsumer setUv2(int u, int v) { return this; }
    @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
}
