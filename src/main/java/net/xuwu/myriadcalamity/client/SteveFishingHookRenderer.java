package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.SteveBoss;
import net.xuwu.myriadcalamity.entity.SteveFishingHook;

public final class SteveFishingHookRenderer extends EntityRenderer<SteveFishingHook, SteveFishingHookRenderer.State> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/fishing/fishing_hook.png");
    private static final RenderType BOBBER = RenderTypes.entityCutoutCull(TEXTURE);
    private static final int LINE_SEGMENTS = 16;

    public static final class State extends EntityRenderState {
        boolean hasOwner;
        Vec3 lineOriginOffset = Vec3.ZERO;
    }

    public SteveFishingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SteveFishingHook hook, State state, float partial) {
        super.extractRenderState(hook, state, partial);
        if (hook.getOwner() instanceof SteveBoss steve) {
            state.hasOwner = true;
            state.lineOriginOffset = rodTip(steve, partial).subtract(hook.getPosition(partial).add(0, 0.18, 0));
        } else {
            state.hasOwner = false;
            state.lineOriginOffset = Vec3.ZERO;
        }
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        stack.pushPose();
        stack.translate(0, 0.18, 0);
        stack.pushPose();
        stack.mulPose(camera.orientation);
        int light = state.lightCoords;
        collector.submitCustomGeometry(stack, BOBBER, (billboard, sprite) -> {
            bobberVertex(sprite, billboard, -0.20F, -0.20F, 0, 1, light);
            bobberVertex(sprite, billboard,  0.20F, -0.20F, 1, 1, light);
            bobberVertex(sprite, billboard,  0.20F,  0.20F, 1, 0, light);
            bobberVertex(sprite, billboard, -0.20F,  0.20F, 0, 0, light);
        });
        stack.popPose();
        if (state.hasOwner) {
            Vec3 end = state.lineOriginOffset;
            float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
            collector.submitCustomGeometry(stack, RenderTypes.lines(), (pose, line) -> renderLine(line, pose, end, width));
        }
        stack.popPose();
        super.submit(state, stack, collector, camera);
    }

    @Override
    protected boolean affectedByCulling(SteveFishingHook entity) {
        return false;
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

    private static void renderLine(VertexConsumer line, PoseStack.Pose pose, Vec3 end, float width) {
        double sag = Math.min(0.65, end.horizontalDistance() * 0.08);
        for (int i = 0; i < LINE_SEGMENTS; i++) {
            double t0 = i / (double) LINE_SEGMENTS;
            double t1 = (i + 1) / (double) LINE_SEGMENTS;
            double x0 = end.x * t0;
            double y0 = end.y * t0 - 4 * sag * t0 * (1 - t0);
            double z0 = end.z * t0;
            double x1 = end.x * t1;
            double y1 = end.y * t1 - 4 * sag * t1 * (1 - t1);
            double z1 = end.z * t1;
            double dx = x1 - x0;
            double dy = y1 - y0;
            double dz = z1 - z0;
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float nx = length > 1.0e-6 ? (float) (dx / length) : 0.0F;
            float ny = length > 1.0e-6 ? (float) (dy / length) : 1.0F;
            float nz = length > 1.0e-6 ? (float) (dz / length) : 0.0F;
            line.addVertex(pose, (float) x0, (float) y0, (float) z0)
                .setColor(30, 26, 22, 255).setNormal(pose, nx, ny, nz).setLineWidth(width);
            line.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(30, 26, 22, 255).setNormal(pose, nx, ny, nz).setLineWidth(width);
        }
    }

    private static void bobberVertex(VertexConsumer sprite, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
        sprite.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
