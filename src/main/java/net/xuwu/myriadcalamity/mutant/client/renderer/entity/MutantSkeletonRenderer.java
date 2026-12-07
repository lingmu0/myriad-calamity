package net.xuwu.myriadcalamity.mutant.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.entity.MutantSkeleton;

/** Original Myriad Calamity GeckoLib renderer for Mutant Skeleton with an articulated ribcage and recurve longbow. */
public class MutantSkeletonRenderer extends EntityRenderer<MutantSkeleton> {
    public static final ResourceLocation TEXTURE_LOCATION = MyriadCalamity.id("textures/entity/mutant_skeleton.png");

    public MutantSkeletonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.75F;
    }

    @Override
    public void render(MutantSkeleton entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        if (entity.isInvisible()) return;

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
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(hurt));
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE_LOCATION));

        PoseStack modelSpace = new PoseStack();
        modelSpace.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        float extraYawRad = applyHeadLook ? -netHeadYaw * Mth.DEG_TO_RAD : 0.0F;
        float extraPitchRad = applyHeadLook ? -headPitch * Mth.DEG_TO_RAD : 0.0F;
        float clockTicks = entity.tickCount + partialTick;
        float blendTicks = clip.equals("idle") || clip.equals("walk") ? 5.0F : 3.0F;
        ZombossGeoRenderer.render(entity, clip, clockTicks, blendTicks,
            "mutant_skeleton", "mutant_skeleton", clip, seconds,
            poseStack, modelSpace, buffer, null, packedLight, overlay, 0xFFFFFFFF,
            null, extraYawRad, extraPitchRad);
    }

    @Override
    public ResourceLocation getTextureLocation(MutantSkeleton entity) {
        return TEXTURE_LOCATION;
    }
}
