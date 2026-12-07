package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Volumetric animated cyan cloud-flame head renderer for Celestial Champion Phase 3 on Minecraft 26.1.2.
 * Uses SubmitNodeCollector + CameraRenderState orientation so it renders cleanly in vanilla and shader packs.
 */
public final class CelestialFlameShader {
    private static final Identifier WHITE_TEX = Identifier.withDefaultNamespace("textures/misc/white.png");

    private CelestialFlameShader() {}

    public static void submitHead(PoseStack entityPose, Matrix4f localAnchorPose, Quaternionf camOrientation,
                                  SubmitNodeCollector collector, float timeSeconds,
                                  float chargeIntensity, float ignitionScale, float entitySeed) {
        if (ignitionScale <= 0.01F || ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;

        Vector4f localOrigin = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F).mul(localAnchorPose);
        float boneScale = Mth.sqrt(
            localAnchorPose.m00() * localAnchorPose.m00()
            + localAnchorPose.m01() * localAnchorPose.m01()
            + localAnchorPose.m02() * localAnchorPose.m02()
        );
        if (boneScale < 0.01F) return;

        float charge = Mth.clamp(chargeIntensity, 0.0F, 1.0F);
        float fade = Mth.clamp(ignitionScale, 0.0F, 1.0F);
        float radius = (1.18F + 0.24F * charge) * boneScale * Mth.clamp(ignitionScale, 0.15F, 1.35F);
        Quaternionf camRot = new Quaternionf(camOrientation);

        entityPose.pushPose();
        entityPose.translate(localOrigin.x, localOrigin.y, localOrigin.z);
        collector.submitCustomGeometry(entityPose, RenderTypes.entityTranslucentEmissive(WHITE_TEX), (entry, vc) -> {
            // 1. Subtle 3D world-vertical rotating cloud slice for overhead / Elytra volume
            float sliceYaw = timeSeconds * 0.45F + entitySeed * Mth.TWO_PI;
            float sc = Mth.cos(sliceYaw) * radius * 0.68F;
            float ss = Mth.sin(sliceYaw) * radius * 0.68F;
            Matrix4f worldM = entry.pose();
            drawRadialDisc3D(vc, worldM, 0.0F, 0.04F * radius, 0.0F,
                new Vector3f(sc, 0.0F, ss), new Vector3f(0.0F, radius * 0.74F, 0.0F),
                0.56F, 0.96F, 1.0F, 0.34F * fade);

            // 2. Camera-facing layered billowing cyan-white lunar cloud + flickering white teardrop flame heart
            PoseStack bb = new PoseStack();
            bb.last().set(entry);
            bb.mulPose(camRot);
            Matrix4f m = bb.last().pose();

            // Outer billowing lunar cyan mist ring (8 swirling radial puffs)
            for (int i = 0; i < 8; i++) {
                float ang = timeSeconds * (0.68F + 0.12F * (i & 1)) + entitySeed * Mth.TWO_PI + i * (Mth.TWO_PI / 8.0F);
                float drift = 0.26F + 0.08F * Mth.sin(timeSeconds * 2.4F + i * 1.7F);
                float ox = Mth.cos(ang) * radius * drift;
                float oy = Mth.sin(ang) * radius * drift * 0.85F + 0.08F * radius;
                float pr = radius * (0.44F + 0.09F * Mth.sin(timeSeconds * 3.3F + i * 2.1F));
                drawRadialDisc(vc, m, ox, oy, -0.07F, pr,
                    0.46F + 0.14F * charge, 0.96F, 1.0F, (0.34F + 0.12F * charge) * fade);
            }

            // Inner luminous mist halo wrapping the core
            drawRadialDisc(vc, m, 0.0F, 0.04F * radius, -0.02F, radius * 0.76F,
                0.76F, 0.99F, 1.0F, (0.56F + 0.16F * charge) * fade);

            // Outer cyan-white flame silhouette tongue
            float sway = Mth.sin(timeSeconds * 6.5F + entitySeed * 6.28F) * radius * 0.09F;
            float sway2 = Mth.cos(timeSeconds * 8.4F + entitySeed * 3.14F) * radius * 0.05F;
            float fh = radius * (0.74F + 0.16F * charge);
            float fw = radius * (0.40F + 0.07F * charge);
            float by = -radius * 0.36F;
            drawFlameTongue(vc, m, fw * 1.18F, fh * 1.12F, by, sway * 1.15F, 0.04F,
                0.68F, 0.98F, 1.0F, 0.62F * fade);

            // Blazing pure-white teardrop flame heart
            drawFlameTongue(vc, m, fw * 0.78F, fh * 0.92F, by + radius * 0.04F, sway2 + sway * 0.55F, 0.08F,
                1.0F, 1.0F, 1.0F, 0.96F * fade);

            // 4 rising incandescent lunar ember sparks drifting above the flame tip
            for (int i = 0; i < 4; i++) {
                float cycle = (timeSeconds * 0.85F + entitySeed + i * 0.25F) % 1.0F;
                float ex = Mth.sin(cycle * 5.2F + i * 2.1F) * radius * 0.34F;
                float ey = by + fh * (0.55F + cycle * 0.72F);
                float er = radius * (0.075F * (1.0F - cycle * 0.7F));
                float ea = (1.0F - cycle) * 0.85F * fade;
                drawRadialDisc(vc, m, ex, ey, 0.10F, er, 0.92F, 1.0F, 1.0F, ea);
            }
        });
        entityPose.popPose();
    }

    private static void drawFlameTongue(VertexConsumer vc, Matrix4f m, float fw, float fh, float by,
                                        float sway, float z, float r, float g, float b, float a) {
        // Lower teardrop bulb
        quadGrad(vc, m,
            -fw, by + fh * 0.30F, z, r, g, b, a * 0.75F,
            0.0F, by, z, r, g, b, a,
            fw, by + fh * 0.30F, z, r, g, b, a * 0.75F,
            0.0F, by + fh * 0.48F, z, r, g, b, a);
        // Upper tapering flame tip
        quadGrad(vc, m,
            -fw * 0.88F, by + fh * 0.34F, z, r, g, b, a * 0.65F,
            0.0F, by + fh * 0.42F, z, r, g, b, a,
            fw * 0.88F, by + fh * 0.34F, z, r, g, b, a * 0.65F,
            sway, by + fh, z, 1.0F, 1.0F, 1.0F, a * 0.18F);
    }

    private static void drawRadialDisc(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                                       float radius, float r, float g, float b, float centerAlpha) {
        int segs = 12;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            quadGrad(vc, m,
                cx, cy, cz, r, g, b, centerAlpha,
                cx + Mth.cos(a0) * radius, cy + Mth.sin(a0) * radius, cz, r, g, b, 0.0F,
                cx + Mth.cos(a1) * radius, cy + Mth.sin(a1) * radius, cz, r, g, b, 0.0F,
                cx, cy, cz, r, g, b, centerAlpha);
        }
    }

    private static void drawRadialDisc3D(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                                         Vector3f right, Vector3f up, float r, float g, float b, float centerAlpha) {
        int segs = 12;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quadGrad(vc, m,
                cx, cy, cz, r, g, b, centerAlpha,
                cx + right.x * c0 + up.x * s0, cy + right.y * c0 + up.y * s0, cz + right.z * c0 + up.z * s0, r, g, b, 0.0F,
                cx + right.x * c1 + up.x * s1, cy + right.y * c1 + up.y * s1, cz + right.z * c1 + up.z * s1, r, g, b, 0.0F,
                cx, cy, cz, r, g, b, centerAlpha);
        }
    }

    private static void quadGrad(VertexConsumer vc, Matrix4f m,
                                 float x0, float y0, float z0, float r0, float g0, float b0, float a0,
                                 float x1, float y1, float z1, float r1, float g1, float b1, float a1,
                                 float x2, float y2, float z2, float r2, float g2, float b2, float a2,
                                 float x3, float y3, float z3, float r3, float g3, float b3, float a3) {
        vc.addVertex(m, x0, y0, z0).setColor(r0, g0, b0, a0).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
        vc.addVertex(m, x1, y1, z1).setColor(r1, g1, b1, a1).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
        vc.addVertex(m, x2, y2, z2).setColor(r2, g2, b2, a2).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
        vc.addVertex(m, x3, y3, z3).setColor(r3, g3, b3, a3).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
    }
}
