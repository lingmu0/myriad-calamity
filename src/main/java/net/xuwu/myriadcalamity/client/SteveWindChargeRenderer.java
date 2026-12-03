package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.xuwu.myriadcalamity.entity.SteveWindCharge;

public final class SteveWindChargeRenderer extends ThrownItemRenderer<SteveWindCharge> {
    public SteveWindChargeRenderer(EntityRendererProvider.Context context) {
        super(context, 1.3F, true);
    }

    @Override
    public void render(SteveWindCharge charge, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        super.render(charge, yaw, partial, pose, buffers, light);
    }
}
