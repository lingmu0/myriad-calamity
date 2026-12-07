package net.xuwu.myriadcalamity.mutant.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.entity.MutantSkeleton;

/** Original Myriad Calamity GeckoLib renderer for Mutant Skeleton with an articulated ribcage and recurve longbow. */
public class MutantSkeletonRenderer extends EntityRenderer<MutantSkeleton, MutantSkeletonRenderer.State> {
    public static final Identifier TEXTURE_LOCATION = MyriadCalamity.id("textures/entity/mutant_skeleton.png");

    public static final class State extends EntityRenderState {
        UUID ownerKey;
        boolean hidden;
        float bodyYaw;
        float extraYawRad;
        float extraPitchRad;
        String clip = "idle";
        float seconds;
        float clockTicks;
        float blendTicks;
        int overlay = OverlayTexture.NO_OVERLAY;
    }

    public MutantSkeletonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.75F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MutantSkeleton entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.hidden = entity.isInvisible();
        if (state.hidden) return;

        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float netHeadYaw = Mth.clamp(Mth.wrapDegrees(headYaw - bodyYaw), -50.0F, 50.0F);
        float headPitch = Mth.clamp(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), -35.0F, 35.0F);

        String clip;
        float seconds;
        boolean applyHeadLook = true;
        if (entity.getAnimation() == MutantSkeleton.MELEE_ANIMATION) {
            clip = "melee";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
        } else if (entity.getAnimation() == MutantSkeleton.CONSTRICT_RIBS_ANIMATION) {
            clip = "constrict";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
            applyHeadLook = false;
        } else if (entity.getAnimation() == MutantSkeleton.SHOOT_ANIMATION) {
            clip = "shoot";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
            applyHeadLook = false;
        } else if (entity.getAnimation() == MutantSkeleton.MULTI_SHOT_ANIMATION) {
            clip = "multi_shot";
            seconds = (entity.getAnimationTick() + partialTick) / 20.0F;
            applyHeadLook = false;
        } else if (entity.walkAnimation.speed(partialTick) > 0.06F) {
            clip = "walk";
            seconds = entity.walkAnimation.position(partialTick) * 0.11F;
        } else {
            clip = "idle";
            seconds = (entity.tickCount + partialTick) / 20.0F;
        }

        boolean hurt = entity.hurtTime > 0 || entity.deathTime > 0;
        state.ownerKey = entity.getUUID();
        state.bodyYaw = bodyYaw;
        state.extraYawRad = applyHeadLook ? -netHeadYaw * Mth.DEG_TO_RAD : 0.0F;
        state.extraPitchRad = applyHeadLook ? -headPitch * Mth.DEG_TO_RAD : 0.0F;
        state.clip = clip;
        state.seconds = seconds;
        state.clockTicks = entity.tickCount + partialTick;
        state.blendTicks = clip.equals("idle") || clip.equals("walk") ? 5.0F : 3.0F;
        state.overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(hurt));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.hidden) {
            UUID ownerKey = state.ownerKey;
            float bodyYaw = state.bodyYaw;
            float extraYawRad = state.extraYawRad;
            float extraPitchRad = state.extraPitchRad;
            String clip = state.clip;
            float seconds = state.seconds;
            float clockTicks = state.clockTicks;
            float blendTicks = state.blendTicks;
            int overlay = state.overlay;
            int packedLight = state.lightCoords;
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE_LOCATION), (entry, vertices) -> {
                PoseStack worldPose = new PoseStack();
                worldPose.last().set(entry);
                PoseStack modelSpace = new PoseStack();
                modelSpace.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
                ZombossGeoRenderer.render(ownerKey, clip, clockTicks, blendTicks,
                    "mutant_skeleton", "mutant_skeleton", clip, seconds,
                    worldPose, modelSpace, vertices, null, packedLight, overlay, 0xFFFFFFFF,
                    null, extraYawRad, extraPitchRad);
            });
        }
        super.submit(state, poseStack, collector, camera);
    }
}
