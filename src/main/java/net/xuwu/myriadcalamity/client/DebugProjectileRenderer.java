package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.DebugProjectile;

public final class DebugProjectileRenderer extends CombatEntityRenderer<DebugProjectile> {
    public DebugProjectileRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    protected void collect(DebugProjectile projectile, float partial, PoseStack pose, CombatGeometry buffers, int light) {
        Vec3 velocity = projectile.flightVelocity();
        if (velocity.lengthSqr() < 1.0E-6) return;
        Vec3 forward = velocity.normalize();
        Vec3 side = YangJianVisuals.side(forward);
        Vec3 up = forward.cross(side);
        var mat = pose.last().pose();
        var quads = buffers.quads();

        double trailLength = Math.min(12.0, velocity.length() * Math.max(0, projectile.tickCount - 1 + partial));
        if (trailLength > .08) {
            Vec3 end = forward.scale(-trailLength);
            int bright = YangJianVisuals.tint(0x75DCFF, .75);
            int clear = YangJianVisuals.tint(0x75DCFF, 0);
            for (Vec3 axis : new Vec3[]{side, up}) {
                Vec3 width = axis.scale(.045);
                YangJianVisuals.quad(quads, mat, width, width.scale(-1), end, end, bright, bright, clear, clear);
            }
        }

        Vec3 tip = forward.scale(.66);
        Vec3 back = forward.scale(-.45);
        for (Vec3 axis : new Vec3[]{side, up}) {
            Vec3 shoulder = axis.scale(.105);
            YangJianVisuals.quad(quads, mat, tip, shoulder, back, shoulder.scale(-1),
                0xFFFFFFFF, 0xFF76DCFF, 0xFF9DE8FF, 0xFF76DCFF);
        }
    }
}
