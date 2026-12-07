package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Custom GPU shader renderer for Celestial Champion Phase 3's luminous billowing cloud-flame head,
 * plus a unified post-cloud deferred translucent pass (`Stage.AFTER_LEVEL`) for vanilla rendering.
 *
 * Why deferred to `AFTER_LEVEL` in vanilla Fast/Fancy/Fabulous?
 * Vanilla `LevelRenderer.renderClouds()` executes AFTER entity batches flush. Any entity-pass translucent
 * layer using `COLOR_WRITE` (no depth write) leaves sky-depth behind itself, allowing distant vanilla
 * clouds to pass depth test and paint dark rectangles over the glowing cloud-flame head, Gestalts,
 * and sky-pillars! Flushing these depth-tested `COLOR_WRITE` VFX at `AFTER_LEVEL` (after clouds and
 * Fabulous compositing, while solid terrain & boss armor depth remain intact and BEFORE first-person
 * hand rendering) eliminates cloud bleed completely in Fast, Fancy, and Fabulous modes while keeping
 * immediate entity-pass rendering whenever Iris/Oculus shader packs or GUI previews are active.
 */
public final class CelestialFlameShader {
    private static final ResourceLocation WHITE_TEX = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static ShaderInstance flameShader;

    private static final RenderType CUSTOM_SHADER_LAYER = RenderType.create(
        "myriad_calamity_celestial_flame_head",
        DefaultVertexFormat.POSITION_TEX_COLOR,
        VertexFormat.Mode.QUADS,
        1024,
        false,
        true,
        RenderType.CompositeState.builder()
            .setShaderState(new RenderStateShard.ShaderStateShard(() -> flameShader))
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .createCompositeState(false)
    );

    // Dedicated immediate buffer isolated from vanilla entity bufferSource (safe across Fabulous & Iris)
    private static final class DeferredBuffers {
        static final MultiBufferSource.BufferSource SOURCE = MultiBufferSource.immediate(new ByteBufferBuilder(16384));
    }

    private static final IdentityHashMap<Matrix4f, PixelFxView> VIEWS = new IdentityHashMap<>();
    private static final List<Consumer<MultiBufferSource>> DEFERRED_VFX = new ArrayList<>();
    @Nullable
    private static PixelFxView activeLevelView;

    private CelestialFlameShader() {}

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(
            new ShaderInstance(
                event.getResourceProvider(),
                MyriadCalamity.id("celestial_flame_head"),
                DefaultVertexFormat.POSITION_TEX_COLOR
            ),
            instance -> flameShader = instance
        );
    }

    /** Clears any lingering frame queues when a client tick ends or the level unloads. */
    public static void clearFrameState() {
        VIEWS.clear();
        DEFERRED_VFX.clear();
        activeLevelView = null;
    }

    /**
     * Captures the world camera view at `AFTER_SKY` and flushes all queued post-cloud Celestial VFX
     * cleanly at `AFTER_LEVEL` (after clouds and Fabulous compositing, right before first-person hand!).
     */
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        var stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            DEFERRED_VFX.clear();
            if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.ORIGINAL) {
                PixelFxView view = PixelFxView.capture(event);
                VIEWS.put(event.getProjectionMatrix(), view);
                activeLevelView = view;
            } else {
                activeLevelView = null;
            }
            return;
        }
        if (stage == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            PixelFxView view = VIEWS.remove(event.getProjectionMatrix());
            if (view == null) view = activeLevelView;
            activeLevelView = null;
            if (view == null || DEFERRED_VFX.isEmpty() || ShaderPackSupport.pass() != ShaderPackSupport.Pass.ORIGINAL) {
                DEFERRED_VFX.clear();
                return;
            }
            List<Consumer<MultiBufferSource>> jobs = new ArrayList<>(DEFERRED_VFX);
            DEFERRED_VFX.clear();
            view.draw(() -> {
                var buffers = DeferredBuffers.SOURCE;
                for (Consumer<MultiBufferSource> job : jobs) {
                    job.accept(buffers);
                }
                buffers.endBatch();
            });
        }
    }

    /**
     * Enqueues a camera-relative translucent VFX draw to run after clouds in vanilla rendering,
     * or executes it immediately into `immediateBuffers` under Iris shader packs / GUI previews.
     */
    public static void submitPostCloud(MultiBufferSource immediateBuffers, Consumer<MultiBufferSource> drawCall) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        if (activeLevelView != null && ShaderPackSupport.pass() == ShaderPackSupport.Pass.ORIGINAL) {
            DEFERRED_VFX.add(drawCall);
        } else {
            drawCall.accept(immediateBuffers);
        }
    }

    /**
     * Renders Phase 3's animated volumetric cloud-flame head anchored to `headAnchorPose`.
     * Automatically defers past vanilla clouds in Fast/Fancy/Fabulous to prevent cloud overlap bugs!
     */
    public static void renderHead(Matrix4f anchorPose, MultiBufferSource buffers,
                                  float timeSeconds, float chargeIntensity, float ignitionScale, float entitySeed) {
        if (ignitionScale <= 0.01F) return;
        ShaderPackSupport.Pass pass = ShaderPackSupport.pass();
        if (pass == ShaderPackSupport.Pass.SHADOW) return;

        // Extract exact camera-space origin and animated bone scale of `head_anchor`
        Vector4f origin = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F).mul(anchorPose);
        float boneScale = Mth.sqrt(
            anchorPose.m00() * anchorPose.m00()
            + anchorPose.m01() * anchorPose.m01()
            + anchorPose.m02() * anchorPose.m02()
        );
        if (boneScale < 0.01F) return;

        float charge = Mth.clamp(chargeIntensity, 0.0F, 1.0F);
        float fade = Mth.clamp(ignitionScale, 0.0F, 1.0F);
        float radius = (1.18F + 0.24F * charge) * boneScale * Mth.clamp(ignitionScale, 0.15F, 1.35F);

        Quaternionf camRot = new Quaternionf(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());

        if (pass == ShaderPackSupport.Pass.ORIGINAL && flameShader != null) {
            submitPostCloud(buffers, targetBuf ->
                renderWithCustomShader(origin, camRot, targetBuf, timeSeconds, radius, charge, fade, entitySeed));
        } else {
            renderShaderPackFallback(origin, camRot, buffers, timeSeconds, radius, charge, fade);
        }
    }

    private static void renderWithCustomShader(Vector4f center, Quaternionf camRot, MultiBufferSource buffers,
                                               float timeSeconds, float radius, float charge, float fade, float seed) {
        VertexConsumer vc = buffers.getBuffer(CUSTOM_SHADER_LAYER);

        // 1. One gentle 3D vertical cloud slice so top-down/Elytra views still read volumetrically without overdraw
        float yaw = timeSeconds * 0.45F;
        float c = Mth.cos(yaw), s = Mth.sin(yaw);
        Vector3f right = new Vector3f(c * radius * 0.88F, 0.0F, s * radius * 0.88F);
        Vector3f up = new Vector3f(0.0F, radius * 0.94F, 0.0F);
        emitShaderQuad(vc, center.x, center.y, center.z, right, up, charge, 0.25F, (seed + 0.31F) % 1.0F, fade * 0.55F);

        // 2. Two crisp camera-facing layered billboards
        Vector3f camRight = new Vector3f(1, 0, 0).rotate(camRot);
        Vector3f camUp = new Vector3f(0, 1, 0).rotate(camRot);
        Vector3f camBack = new Vector3f(0, 0, 1).rotate(camRot);

        // Billowing luminous cyan-white lunar cloud halo
        emitBillboardShaderQuad(vc, center, camRight, camUp, camBack, -0.06F * radius, radius * 1.06F,
            charge, 0.35F, seed, fade * 0.96F);
        // Front flickering pure-white teardrop flame heart + rising embers
        emitBillboardShaderQuad(vc, center, camRight, camUp, camBack, 0.14F * radius, radius * 0.86F,
            charge, 0.94F, (seed + 0.77F) % 1.0F, fade);
    }

    private static void emitBillboardShaderQuad(VertexConsumer vc, Vector4f center,
                                                Vector3f camRight, Vector3f camUp, Vector3f camBack,
                                                float depthOffset, float halfSize,
                                                float charge, float mode, float seed, float alpha) {
        float cx = center.x + camBack.x * depthOffset;
        float cy = center.y + camBack.y * depthOffset;
        float cz = center.z + camBack.z * depthOffset;
        Vector3f r = new Vector3f(camRight).mul(halfSize);
        Vector3f u = new Vector3f(camUp).mul(halfSize);
        emitShaderQuad(vc, cx, cy, cz, r, u, charge, mode, seed, alpha);
    }

    private static void emitShaderQuad(VertexConsumer vc, float cx, float cy, float cz,
                                       Vector3f right, Vector3f up,
                                       float charge, float mode, float seed, float alpha) {
        int r = Mth.clamp((int) (charge * 255.0F), 0, 255);
        int g = Mth.clamp((int) (mode * 255.0F), 0, 255);
        int b = Mth.clamp((int) (seed * 255.0F), 0, 255);
        int a = Mth.clamp((int) (alpha * 255.0F), 0, 255);

        vc.addVertex(cx - right.x - up.x, cy - right.y - up.y, cz - right.z - up.z).setUv(0.0F, 1.0F).setColor(r, g, b, a);
        vc.addVertex(cx + right.x - up.x, cy + right.y - up.y, cz + right.z - up.z).setUv(1.0F, 1.0F).setColor(r, g, b, a);
        vc.addVertex(cx + right.x + up.x, cy + right.y + up.y, cz + right.z + up.z).setUv(1.0F, 0.0F).setColor(r, g, b, a);
        vc.addVertex(cx - right.x + up.x, cy - right.y + up.y, cz - right.z + up.z).setUv(0.0F, 0.0F).setColor(r, g, b, a);
    }

    /** ShaderPack / Iris-compatible volumetric layered fallback (billboarded cyan cloud puffs + animated white flame). */
    private static void renderShaderPackFallback(Vector4f center, Quaternionf camRot, MultiBufferSource buffers,
                                                 float timeSeconds, float radius, float charge, float fade) {
        PoseStack ps = new PoseStack();
        ps.translate(center.x, center.y, center.z);
        ps.mulPose(camRot);
        Matrix4f m = ps.last().pose();

        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        for (int i = 0; i < 6; i++) {
            float ang = timeSeconds * 0.7F + i * (Mth.TWO_PI / 6.0F);
            float ox = Mth.cos(ang) * radius * 0.28F;
            float oy = Mth.sin(ang) * radius * 0.24F + 0.05F * radius;
            float pr = radius * (0.48F + 0.08F * Mth.sin(timeSeconds * 3.1F + i));
            drawBillboardDisc(vc, m, ox, oy, -0.06F, pr, 0.62F, 0.97F, 1.0F, 0.28F * fade);
        }
        drawBillboardDisc(vc, m, 0.0F, 0.02F * radius, 0.0F, radius * 0.68F, 0.84F, 0.99F, 1.0F, 0.45F * fade);
        float sway = Mth.sin(timeSeconds * 6.5F) * radius * 0.09F;
        float fh = radius * (0.62F + 0.14F * charge);
        float fw = radius * (0.34F + 0.06F * charge);
        float by = -radius * 0.34F;
        quadEmissive(vc, m, -fw, by + fh * 0.28F, 0.08F, 0.0F, by, 0.08F,
            fw, by + fh * 0.28F, 0.08F, sway, by + fh, 0.08F, 1.0F, 1.0F, 1.0F, 0.94F * fade);
    }

    private static void drawBillboardDisc(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                                          float radius, float r, float g, float b, float a) {
        int segs = 10;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            quadEmissive(vc, m,
                cx, cy, cz,
                cx + Mth.cos(a0) * radius, cy + Mth.sin(a0) * radius, cz,
                cx + Mth.cos(a1) * radius, cy + Mth.sin(a1) * radius, cz,
                cx, cy, cz,
                r, g, b, a);
        }
    }

    private static void quadEmissive(VertexConsumer vc, Matrix4f m,
                                     float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3,
                                     float r, float g, float b, float a) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
    }
}
