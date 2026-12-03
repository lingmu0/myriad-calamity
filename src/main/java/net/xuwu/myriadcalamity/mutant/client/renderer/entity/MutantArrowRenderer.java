package net.xuwu.myriadcalamity.mutant.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.mutant.world.entity.projectile.MutantArrow;

/** Original Myriad Calamity GeckoLib renderer for Mutant Arrow heavy bone bolts. */
public class MutantArrowRenderer extends EntityRenderer<MutantArrow> {
    public static final ResourceLocation TEXTURE_LOCATION = MyriadCalamity.id("textures/entity/mutant_arrow.png");

    public MutantArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(MutantArrow mutantArrow, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public void render(MutantArrow mutantArrow, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource multiBufferSource, int packedLight) {
        super.render(mutantArrow, entityYaw, partialTick, poseStack, multiBufferSource, packedLight);
        float yaw = Mth.lerp(partialTick, mutantArrow.yRotO, mutantArrow.getYRot());
        float pitch = Mth.lerp(partialTick, mutantArrow.xRotO, mutantArrow.getXRot());
        float seconds = (mutantArrow.tickCount + partialTick) / 20.0F;
        VertexConsumer buffer = multiBufferSource.getBuffer(RenderType.entityTranslucent(TEXTURE_LOCATION));

        int clones = Math.max(1, mutantArrow.getClones());
        for (int i = 0; i < clones; ++i) {
            PoseStack modelSpace = new PoseStack();
            Vec3 trail = mutantArrow.getDeltaMovement().scale(-0.1 * i);
            modelSpace.translate(trail.x, trail.y, trail.z);
            modelSpace.mulPose(Axis.YP.rotationDegrees(yaw));
            modelSpace.mulPose(Axis.XP.rotationDegrees(pitch));
            modelSpace.scale(1.05F, 1.05F, 1.05F);
            float alpha = Mth.clamp(1.0F - i * 0.08F, 0.15F, 1.0F);
            int color = (Math.round(alpha * 255.0F) << 24) | 0xFFFFFF;
            ZombossGeoRenderer.render("mutant_arrow", "mutant_arrow", "spin", seconds,
                poseStack, modelSpace, buffer, null, packedLight, OverlayTexture.NO_OVERLAY, color,
                null, 0.0F, 0.0F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(MutantArrow mutantArrow) {
        return TEXTURE_LOCATION;
    }
}
