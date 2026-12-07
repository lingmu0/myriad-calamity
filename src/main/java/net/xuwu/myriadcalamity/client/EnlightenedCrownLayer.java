package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.item.EnlightenedCrownItem;

/**
 * Renders the 3D hovering 5-crystal v7 Cartoon-MC Enlightened Crown orbiting above the head
 * of any player wearing it on Minecraft 26.1.2.
 */
public final class EnlightenedCrownLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier CROWN_TEX = MyriadCalamity.id("textures/entity/enlightened_crown.png");

    public EnlightenedCrownLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible) return;
        if (!(state.headEquipment.getItem() instanceof EnlightenedCrownItem)) return;

        poseStack.pushPose();
        getParentModel().getHead().translateAndRotate(poseStack);
        poseStack.translate(0.0F, -0.22F, 0.0F);
        CelestialMeshModel.get("enlightened_crown").submitInLivingModelSpace(
            "orbit", state.ageInTicks / 20.0F, poseStack, 1.0F,
            submitNodeCollector, CROWN_TEX, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poseStack.popPose();
    }
}
