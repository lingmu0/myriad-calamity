package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.DivineDragon;
import net.xuwu.myriadcalamity.entity.DivineDragonHitboxes;
import net.xuwu.myriadcalamity.entity.DivineDragonMath;
import net.xuwu.myriadcalamity.world.DivineArena;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renderer for the 2.25x Sekiro Divine Dragon:
 *   - Non-mirrored 1:1 Sekiro/Blockbench orientation (Seven-Branched Sword on viewer's left)
 *   - Live swept Sword-Arc Slash Ribbons painted right off the Seven-Branched Sword during every cleave
 *   - Jaw-originating volumetric Sweeping Gale Breath cyclone cannon
 *   - Wide straight crimson-gold Grab Corridor + airborne golden celestial thunder prison
 */
public final class DivineDragonRenderer extends MobRenderer<DivineDragon, DivineDragonModel> {
    public static final float MODEL_SCALE = 2.25F;
    public static final ResourceLocation TEXTURE = MyriadCalamity.id("textures/entity/divine_dragon.png");
    private final GroundProbe groundProbe = new GroundProbe();

    public DivineDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new DivineDragonModel(context.getResourceManager()), 0.0F);
        this.addLayer(new GlowShellLayer(this));
    }

    @Override
    protected void scale(DivineDragon boss, PoseStack pose, float partial) {
        pose.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }

    private static final class GlowShellLayer extends RenderLayer<DivineDragon, DivineDragonModel> {
        GlowShellLayer(RenderLayerParent<DivineDragon, DivineDragonModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DivineDragon boss,
                           float limbSwing, float limbSwingAmount, float partial, float age,
                           float headYaw, float headPitch) {
            if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW
                    || boss.isInvisible() || boss.isIntroConcealed(partial)) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentCull(TEXTURE));
            getParentModel().renderGlowShells(pose, vc, LivingEntityRenderer.getOverlayCoords(boss, 0.0F), 1.0F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(DivineDragon boss) {
        return TEXTURE;
    }

    @Override
    protected float getFlipDegrees(DivineDragon boss) {
        return 0.0F;
    }

    @Override
    public boolean shouldRender(DivineDragon boss, Frustum frustum, double camX, double camY, double camZ) {
        return boss.shouldRender(camX, camY, camZ) && frustum.isVisible(boss.getBoundingBoxForCulling());
    }

    @Override
    protected RenderType getRenderType(DivineDragon boss, boolean visible, boolean translucent, boolean glowing) {
        if (boss.isDissolving()) return RenderType.entityTranslucent(TEXTURE);
        return RenderType.entityCutoutNoCull(TEXTURE);
    }

    @Override
    public void render(DivineDragon boss, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // Stay completely concealed until the colossal Sakura Tree lightning strike & white flash reveal the boss!
        if (boss.isIntroConcealed(partial)) return;

        int act = boss.action();
        boolean arena = boss.isArenaBoss() || boss.level().dimension().equals(DivineArena.LEVEL);
        float bodyRot = Mth.rotLerp(partial, boss.yBodyRotO, boss.yBodyRot);
        double lift = !arena && (act == DivineDragon.STAGGER_COLLAPSE || boss.isDissolving())
            ? groundLift(boss, partial, bodyRot) : 0.0;
        pose.pushPose();
        pose.translate(0.0, lift, 0.0);
        super.render(boss, yaw, partial, pose, buffers, light);
        pose.popPose();
        if (boss.isDissolving() || ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;

        VertexConsumer v = CombatEffectRenderLayer.buffer(buffers);
        Matrix4f mat = pose.last().pose();
        double floorOffset = arena ? (129.05 - boss.getY()) : -21.0;

        // 1. Sleek layered jade-white wind exclusion perimeter around the base
        float actAge = Math.max(0.0F, boss.actionAge(partial));
        double barrierFade = act == DivineDragon.INTRO_AWAKEN
            ? Mth.clamp((actAge - DivineDragonMath.INTRO_REVEAL_TICK) / 24.0F, 0.0F, 1.0F)
            : 1.0;
        double pulse = (0.72 + 0.28 * Math.sin((boss.tickCount + partial) * 0.08)) * barrierFade;
        Vec3 base = new Vec3(0.0, floorOffset, 0.0);
        if (pulse > 0.02) {
            YangJianVisuals.ring(v, mat, base, DivineDragonMath.EXCLUSION_RADIUS,
                0.38, YangJianVisuals.tint(DivineDragonVfx.JADE.body(), 0.26 * pulse));
            YangJianVisuals.ring(v, mat, base.add(0, 0.05, 0), DivineDragonMath.EXCLUSION_RADIUS,
                0.10, YangJianVisuals.tint(DivineDragonVfx.JADE.core(), 0.48 * pulse));
        }
        // 2. Live Seven-Branched Sword slash arc ribbon during sword-swing actions (makes wind blades visibly rip off the blade!)
        if (boss.isSwordSlashAction(act) && actAge > DivineDragon.ATTACK_BLEND_TICKS) {
            renderSwordSwingTrail(v, mat, boss, act, actAge, bodyRot);
        }

        // 3. Two-Pass 120-deg Diagonal Sweeping Gale Breath (Pass 1: 24..72t, instant switch: 72..80t, Pass 2: 80..128t)
        if (act == DivineDragon.SWEEPING_GALE_BREATH && actAge >= 10.0F && actAge <= 132.0F) {
            renderGaleBreath(v, mat, boss, actAge, bodyRot, floorOffset);
        }

        // 4. Sky-Bite Thunder Throw: wide straight crimson-gold danger corridor + airborne celestial thunder prison!
        if (act == DivineDragon.SKY_BITE_THROW) {
            renderSkyBiteVisuals(v, mat, boss, actAge, floorOffset);
        }

        // 5. Stagger Collapse sacred golden head weakpoint resonance ring
        if (act == DivineDragon.STAGGER_COLLAPSE) {
            double sPulse = 0.65 + 0.35 * Math.sin(actAge * 0.35);
            float time = DivineDragonMath.staggerAnimationSeconds(actAge);
            double[] head = new double[3];
            DivineDragonHitboxes.sampleWorld("stagger_collapse", time, DivineDragonHitboxes.HEAD,
                0.0, lift, 0.0, bodyRot, head);
            Vec3 headRel = new Vec3(head[0], head[1], head[2]);
            YangJianVisuals.ring(v, mat, headRel.add(0, -1.5, 0), 7.8, 0.28,
                YangJianVisuals.tint(DivineDragonVfx.GOLD.core(), 0.65 * sPulse));
            DivineDragonVfx.drawPolygonRing(v, mat, headRel.add(0, -1.3, 0), 8.6, 6, actAge * 0.14, 0.16,
                YangJianVisuals.tint(DivineDragonVfx.GOLD.body(), 0.55 * sPulse));
        }
    }

    private double groundLift(DivineDragon boss, float partial, float bodyRot) {
        // Measure the same blended pose and shell that will be drawn by super.render.
        // This also covers fractional frames and transitions from attack clips.
        float age = getBob(boss, partial);
        DivineDragonModel model = getModel();
        model.setupAnim(boss, 0.0F, 0.0F, age, 0.0F, 0.0F);

        PoseStack probePose = new PoseStack();
        setupRotations(boss, probePose, age, bodyRot, partial);
        probePose.scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE);
        probePose.translate(0.0F, -1.501F, 0.0F);
        groundProbe.lowestY = 0.001F;
        model.renderToBuffer(probePose, groundProbe, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F);
        model.renderGlowShells(probePose, groundProbe, 0, 1.0F);
        return Math.max(0.0, 0.001 - groundProbe.lowestY);
    }

    private static final class GroundProbe implements VertexConsumer {
        private float lowestY;

        @Override
        public VertexConsumer vertex(Matrix4f matrix, float x, float y, float z) {
            float height = matrix.m01() * x + matrix.m11() * y + matrix.m21() * z + matrix.m31();
            lowestY = Math.min(lowestY, height);
            return this;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            lowestY = Math.min(lowestY, (float) y);
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public VertexConsumer normal(Matrix3f matrix, float x, float y, float z) { return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }

    private static void renderSwordSwingTrail(VertexConsumer v, Matrix4f mat, DivineDragon boss,
                                              int act, float actAge, float bodyRot) {
        String clip = DivineDragon.clipNameForAction(act);
        float nowSec = actAge / 20.0F;
        // Baked anchors match the visible sword once the model has finished entering this clip.
        float firstSec = Math.max(DivineDragon.ATTACK_BLEND_TICKS / 20.0F, nowSec - 0.34F);
        double[] tmpS = new double[3];
        double[] tmpC = new double[3];
        int samples = 9;
        Vec3[] innerPts = new Vec3[samples];
        Vec3[] outerPts = new Vec3[samples];
        double totalTravel = 0.0;
        Vec3 prev = null;
        for (int i = 0; i < samples; i++) {
            float tSec = Mth.lerp((float) i / (samples - 1), firstSec, nowSec);
            DivineDragonHitboxes.sampleWorld(clip, tSec, DivineDragonHitboxes.SWORD, 0, 0, 0, bodyRot, tmpS);
            DivineDragonHitboxes.sampleWorld(clip, tSec, DivineDragonHitboxes.CHEST, 0, 0, 0, bodyRot, tmpC);
            Vec3 sw = new Vec3(tmpS[0], tmpS[1], tmpS[2]);
            Vec3 ch = new Vec3(tmpC[0], tmpC[1], tmpC[2]);
            Vec3 outDir = sw.subtract(ch);
            if (outDir.lengthSqr() > 1e-4) outDir = outDir.normalize();
            else outDir = new Vec3(0, 1, 0);
            innerPts[i] = sw.subtract(outDir.scale(3.2));
            outerPts[i] = sw.add(outDir.scale(7.2));
            if (prev != null) totalTravel += sw.distanceTo(prev);
            prev = sw;
        }
        // Only flash brightly when the Seven-Branched Sword is actively whipping at high speed!
        double speedIntensity = Mth.clamp((totalTravel - 6.0) / 24.0, 0.0, 1.0);
        if (speedIntensity > 0.05) {
            DivineDragonVfx.swordSlashRibbon(v, mat, innerPts, outerPts, speedIntensity * 0.92);
        }
    }

    private static void renderGaleBreath(VertexConsumer v, Matrix4f mat, DivineDragon boss,
                                         float actAge, float bodyRot, double floorOffset) {
        double[] mouthW = new double[3];
        DivineDragonHitboxes.sampleWorld("sweeping_gale_breath", actAge / 20.0F,
            DivineDragonHitboxes.MOUTH, 0, 0, 0, bodyRot, mouthW);
        Vec3 mouthOrigin = new Vec3(mouthW[0], mouthW[1], mouthW[2]);

        double sweepYawDeg = boss.galeBreathYawDeg(actAge);
        double rad = Math.toRadians(sweepYawDeg);
        Vec3 dir = new Vec3(-Math.sin(rad), 0.0, Math.cos(rad)).normalize();
        Vec3 endTarget = dir.scale(boss.breathTargetRadius()).add(0.0, floorOffset + 0.55, 0.0);

        // Initial charge (t=10..24) OR snappy 8-tick reversal re-inhale (t=72..80)
        if (!DivineDragonMath.isGaleBreathFiring(actAge)) {
            if (actAge > 128.0F) return;
            float charge = actAge < 24.0F
                ? Mth.clamp((actAge - 10.0F) / 14.0F, 0.0F, 1.0F)
                : Mth.clamp((actAge - 72.0F) / 8.0F, 0.25F, 1.0F);
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
            Vec3 up = new Vec3(0, 1, 0);
            DivineDragonVfx.orientedRing(v, mat, mouthOrigin, side, up, 4.8 * (1.15 - 0.60 * charge), 0.28,
                YangJianVisuals.tint(DivineDragonVfx.JADE.core(), 0.78 * charge));
            DivineDragonVfx.orientedRing(v, mat, mouthOrigin, side, up, 7.2 * (1.10 - 0.50 * charge), 0.20,
                YangJianVisuals.tint(DivineDragonVfx.SAKURA.body(), 0.52 * charge));
            return;
        }

        float fade;
        if (actAge <= 72.0F) {
            fade = actAge > 68.0F ? (72.0F - actAge) / 4.0F : Math.min(1.0F, (actAge - 24.0F) / 3.0F);
        } else {
            fade = actAge > 124.0F ? (128.0F - actAge) / 4.0F : Math.min(1.0F, (actAge - 80.0F) / 3.0F);
        }
        DivineDragonVfx.galeCycloneBeam(v, mat, mouthOrigin, endTarget, actAge, fade, boss.getId() + 17);
    }

    private static void renderSkyBiteVisuals(VertexConsumer v, Matrix4f mat, DivineDragon boss,
                                             float actAge, double floorOffset) {
        int gs = boss.grabState();

        // 1. Wide straight crimson-gold danger corridor (11 blocks wide, 34..74 blocks deep!)
        if (gs == DivineDragon.GRAB_TELEGRAPH && actAge <= 42.0F) {
            double rad = Math.toRadians(boss.grabCorridorYawDeg());
            Vec3 dir = new Vec3(-Math.sin(rad), 0.0, Math.cos(rad)).normalize();
            Vec3 originFloor = new Vec3(0.0, floorOffset + 0.09, 0.0);
            DivineDragonVfx.grabDangerCorridor(v, mat, originFloor, dir,
                DivineDragonMath.GRAB_CORRIDOR_MIN_RANGE,
                DivineDragonMath.GRAB_CORRIDOR_MAX_RANGE,
                DivineDragonMath.GRAB_CORRIDOR_HALF_WIDTH,
                actAge, actAge >= 24.0F);
        }

        // 2. Airborne golden celestial thunder prison & 4 forked execution bolts (t = 56..118)
        if (gs == DivineDragon.GRAB_AIR_THUNDER && actAge >= 56.0F && actAge <= 120.0F) {
            Vec3 airRel = new Vec3(boss.grabAirX() - boss.getX(), boss.grabAirY() - boss.getY(), boss.grabAirZ() - boss.getZ());
            DivineDragonVfx.skyThunderPrison(v, mat, airRel, actAge, boss.getId() + 73);
        }
    }
}
