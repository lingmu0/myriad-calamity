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
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.mutant.world.entity.MutantSkeletonBodyPart;

/** Original Myriad Calamity GeckoLib renderer for shattered Mutant Skeleton bone parts. */
public class BodyPartRenderer extends EntityRenderer<MutantSkeletonBodyPart> {
    public static final ResourceLocation TEXTURE_LOCATION = ResourceLocation.fromNamespaceAndPath("myriad_calamity", "textures/entity/mutant_skeleton_parts.png");

    public BodyPartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.25F;
    }

    public static String boneForPart(int part) {
        if (part == 0) return "pelvis";
        if (part >= 1 && part < 19) return "rib";
        if (part == 19) return "skull";
        if (part == 20) return "spine";
        if (part >= 21 && part < 29) return "limb";
        if (part == 29 || part == 30) return "shoulder_pad";
        return "rib";
    }

    @Override
    public void render(MutantSkeletonBodyPart entityIn, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource bufferIn, int packedLightIn) {
        super.render(entityIn, entityYaw, partialTicks, poseStack, bufferIn, packedLightIn);
        PoseStack modelSpace = new PoseStack();
        modelSpace.translate(0.0F, 0.24F, 0.0F);
        modelSpace.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entityIn.yRotO, entityIn.getYRot())));
        modelSpace.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTicks, entityIn.xRotO, entityIn.getXRot())));
        modelSpace.scale(1.1F, 1.1F, 1.1F);
        VertexConsumer buffer = bufferIn.getBuffer(RenderType.entityCutoutNoCull(TEXTURE_LOCATION));
        ZombossGeoRenderer.render("mutant_skeleton_parts", "mutant_skeleton_parts", "rest", 0.0F,
            poseStack, modelSpace, buffer, null, packedLightIn, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
            boneForPart(entityIn.getPart()), 0.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(MutantSkeletonBodyPart entity) {
        return TEXTURE_LOCATION;
    }
}
