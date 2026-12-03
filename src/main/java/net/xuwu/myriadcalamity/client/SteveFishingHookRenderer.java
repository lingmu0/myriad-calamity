package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.SteveBoss;
import net.xuwu.myriadcalamity.entity.SteveFishingHook;

public final class SteveFishingHookRenderer extends EntityRenderer<SteveFishingHook> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/fishing_hook.png");
    private static final RenderType BOBBER = RenderType.entityCutout(TEXTURE);
    private static final int LINE_SEGMENTS = 16;

    public SteveFishingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SteveFishingHook hook, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        stack.pushPose();
        stack.translate(0, 0.18, 0);
        stack.pushPose();
        stack.mulPose(entityRenderDispatcher.cameraOrientation());
        PoseStack.Pose billboard = stack.last();
        VertexConsumer sprite = buffers.getBuffer(BOBBER);
        bobberVertex(sprite, billboard, -0.20F, -0.20F, 0, 1, light);
        bobberVertex(sprite, billboard,  0.20F, -0.20F, 1, 1, light);
        bobberVertex(sprite, billboard,  0.20F,  0.20F, 1, 0, light);
        bobberVertex(sprite, billboard, -0.20F,  0.20F, 0, 0, light);
        stack.popPose();
        if (hook.getOwner() instanceof SteveBoss steve) {
            Vec3 fromHook = rodTip(steve, partial).subtract(hook.getPosition(partial).add(0, 0.18, 0));
            renderLine(buffers.getBuffer(RenderType.lineStrip()), stack.last(), fromHook);
        }
        stack.popPose();
    }

    private static Vec3 rodTip(SteveBoss steve, float partial) {
        double yaw = Mth.rotLerp(partial, steve.yBodyRotO, steve.yBodyRot) * Mth.DEG_TO_RAD;
        double side = steve.getMainArm() == HumanoidArm.RIGHT ? 0.35 : -0.35;
        double swing = Mth.sin(Mth.sqrt(steve.getAttackAnim(partial)) * Mth.PI);
        double reach = 0.70 + 0.1 * swing;
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        return steve.getEyePosition(partial).add(-cos * side - sin * reach, -0.45 + swing * 0.24,
            -sin * side + cos * reach);
    }

    private static void renderLine(VertexConsumer line, PoseStack.Pose pose, Vec3 end) {
        double sag = Math.min(0.65, end.horizontalDistance() * 0.08);
        for (int i = 0; i <= LINE_SEGMENTS; i++) {
            double t = i / (double) LINE_SEGMENTS;
            double y = end.y * t - 4 * sag * t * (1 - t);
            Vec3 tangent = new Vec3(end.x, end.y - 4 * sag * (1 - 2 * t), end.z).normalize();
            line.vertex(pose.pose(), (float) (end.x * t), (float) y, (float) (end.z * t)).color(30, 26, 22, 255)
                .normal(pose.normal(), (float) tangent.x, (float) tangent.y, (float) tangent.z).endVertex();
        }
    }

    private static void bobberVertex(VertexConsumer sprite, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
        sprite.vertex(pose.pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 0, 1).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SteveFishingHook hook) {
        return TEXTURE;
    }
}
