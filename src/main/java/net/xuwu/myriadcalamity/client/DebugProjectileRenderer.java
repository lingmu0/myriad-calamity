package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.DebugProjectile;
import org.joml.Matrix4f;

public final class DebugProjectileRenderer extends EntityRenderer<DebugProjectile> {
    public DebugProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(DebugProjectile projectile, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        Vec3 velocity = projectile.flightVelocity();
        if (velocity.lengthSqr() > 0) {
            Vec3 forward = velocity.normalize();
            Vec3 side = YangJianVisuals.side(forward);
            Vec3 up = forward.cross(side);
            VertexConsumer vertices = CombatEffectRenderLayer.buffer(buffers);
            Matrix4f matrix = pose.last().pose();
            double trailLength = Mth.clamp(velocity.length() * .65, 1.1, 5.0);
            renderRibbon(vertices, matrix, forward, side, trailLength);
            renderRibbon(vertices, matrix, forward, up, trailLength);
        }
        super.render(projectile, yaw, partialTick, pose, buffers, light);
    }

    private static void renderRibbon(VertexConsumer vertices, Matrix4f matrix, Vec3 forward, Vec3 axis, double trailLength) {
        Vec3 tail = forward.scale(-0.6);
        Vec3 farTail = tail.subtract(forward.scale(trailLength));
        Vec3 trailWidth = axis.scale(.077);
        int glow = YangJianVisuals.tint(0x47CFFF, .68);
        int transparent = YangJianVisuals.tint(0x47CFFF, 0);
        YangJianVisuals.quad(vertices, matrix, tail.subtract(trailWidth), tail.add(trailWidth),
            farTail, farTail, glow, glow, transparent, transparent);

        Vec3 tip = forward.scale(.67);
        Vec3 shoulder = axis.scale(.135);
        YangJianVisuals.quad(vertices, matrix, tip, shoulder, tail, shoulder.scale(-1),
            0xFFF4FFFF, 0xEB76DFFF, 0xE043BCFF, 0xEB76DFFF);
        Vec3 core = axis.scale(.045);
        YangJianVisuals.quad(vertices, matrix, tip, core, tail, core.scale(-1), 0xFFE8FCFF);
    }

    @Override
    public ResourceLocation getTextureLocation(DebugProjectile projectile) {
        return CombatEffectRenderLayer.COMBAT_QUAD;
    }
}
