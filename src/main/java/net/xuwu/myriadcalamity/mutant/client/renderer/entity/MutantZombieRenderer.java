package net.xuwu.myriadcalamity.mutant.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.entity.MutantZombie;

/** Original Myriad Calamity GeckoLib renderer for Mutant Zombie. */
public class MutantZombieRenderer extends EntityRenderer<MutantZombie, MutantZombieRenderer.State> {
    public static final Identifier TEXTURE_LOCATION = MyriadCalamity.id("textures/entity/mutant_zombie.png");

    public static final class State extends EntityRenderState {
        UUID ownerKey;
        boolean hidden;
        boolean translucent;
        float bodyYaw;
        float extraYawRad;
        float extraPitchRad;
        String clip = "idle";
        String clipKey = "idle";
        float seconds;
        float clockTicks;
        float blendTicks;
        int overlay = OverlayTexture.NO_OVERLAY;
        int color = 0xFFFFFFFF;
    }

    public MutantZombieRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.0F;
    }

    @Override
    protected AABB getBoundingBoxForCulling(MutantZombie entity) {
        return entity.getBoundingBox().inflate(1.0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MutantZombie entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.hidden = entity.isInvisible() && entity.vanishTime <= 0;
        if (state.hidden) return;

        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float netHeadYaw = Mth.clamp(Mth.wrapDegrees(headYaw - bodyYaw), -45.0F, 45.0F);
        float headPitch = Mth.clamp(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), -25.0F, 25.0F);

        String clip;
        float seconds;
        boolean applyHeadLook = true;
        if (entity.deathTime > 0) {
            applyHeadLook = false;
            if (entity.deathTime <= 100) {
                clip = "knockdown";
                seconds = Math.min(1.0F, (entity.deathTime - 1 + partialTick) / 20.0F);
            } else {
                clip = "revive";
                seconds = (entity.deathTime - 100 + partialTick) / 20.0F;
            }
        } else if (entity.getAnimation() == MutantZombie.SLAM_GROUND_ANIMATION) {
            clip = "slam";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
        } else if (entity.getAnimation() == MutantZombie.THROW_ANIMATION) {
            clip = "throw";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
        } else if (entity.getAnimation() == MutantZombie.ROAR_ANIMATION) {
            clip = "roar";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
            applyHeadLook = false;
        } else if (entity.walkAnimation.speed(partialTick) > 0.06F) {
            clip = "walk";
            seconds = entity.walkAnimation.position(partialTick) * 0.10F;
        } else {
            clip = "idle";
            seconds = (entity.tickCount + partialTick) / 20.0F;
        }

        float alpha = entity.vanishTime > 0
            ? Mth.clamp(1.0F - (entity.vanishTime + partialTick) / 100.0F * 0.6F, 0.1F, 1.0F)
            : 1.0F;
        boolean hurt = entity.hurtTime > 0 || (entity.deathTime > 0 && entity.getRemainingLives() <= 0);
        state.ownerKey = entity.getUUID();
        state.translucent = entity.vanishTime > 0;
        state.bodyYaw = bodyYaw;
        state.extraYawRad = applyHeadLook ? -netHeadYaw * Mth.DEG_TO_RAD : 0.0F;
        state.extraPitchRad = applyHeadLook ? -headPitch * Mth.DEG_TO_RAD : 0.0F;
        state.clip = clip;
        state.clipKey = entity.deathTime > 0 ? ("death:" + clip) : clip;
        state.seconds = seconds;
        state.clockTicks = entity.tickCount + partialTick;
        state.blendTicks = clip.equals("idle") || clip.equals("walk") ? 5.0F
            : (clip.equals("slam") || clip.equals("throw") ? 2.5F : 4.0F);
        state.overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(hurt));
        state.color = (Math.round(alpha * 255.0F) << 24) | 0xFFFFFF;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.hidden) {
            UUID ownerKey = state.ownerKey;
            float bodyYaw = state.bodyYaw;
            float extraYawRad = state.extraYawRad;
            float extraPitchRad = state.extraPitchRad;
            String clip = state.clip;
            String clipKey = state.clipKey;
            float seconds = state.seconds;
            float clockTicks = state.clockTicks;
            float blendTicks = state.blendTicks;
            int overlay = state.overlay;
            int color = state.color;
            int packedLight = state.lightCoords;
            RenderType renderType = state.translucent
                ? RenderTypes.entityTranslucent(TEXTURE_LOCATION)
                : RenderTypes.entityCutout(TEXTURE_LOCATION);
            collector.submitCustomGeometry(poseStack, renderType, (entry, vertices) -> {
                PoseStack worldPose = new PoseStack();
                worldPose.last().set(entry);
                PoseStack modelSpace = new PoseStack();
                modelSpace.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
                ZombossGeoRenderer.render(ownerKey, clipKey, clockTicks, blendTicks,
                    "mutant_zombie", "mutant_zombie", clip, seconds,
                    worldPose, modelSpace, vertices, null, packedLight, overlay, color,
                    null, extraYawRad, extraPitchRad);
            });
        }
        super.submit(state, poseStack, collector, camera);
    }
}
