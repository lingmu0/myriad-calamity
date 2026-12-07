package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.item.EnlightenedCrownItem;

/**
 * Renders the 3D hovering 5-crystal v7 Cartoon-MC Enlightened Crown orbiting above the head
 * of any player wearing it.
 */
public final class EnlightenedCrownLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation CROWN_TEX = MyriadCalamity.id("textures/entity/enlightened_crown.png");

    public EnlightenedCrownLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        if (!(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof EnlightenedCrownItem)) return;

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        // PlayerRenderer is already in vanilla LivingEntityRenderer Y-down space (-Y is up, -Z is front).
        // Offset slightly above the head cube top (y = -0.5) so the 5 octahedral diamonds orbit cleanly above the brow.
        poseStack.translate(0.0F, -0.22F, 0.0F);
        CelestialMeshModel.get("enlightened_crown").renderInLivingModelSpace(
            "orbit", ageInTicks / 20.0F, poseStack, 1.0F,
            bufferSource, CROWN_TEX, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poseStack.popPose();
    }
}
