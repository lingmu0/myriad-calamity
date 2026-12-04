package net.xuwu.myriadcalamity.mutant.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.mutant.world.entity.projectile.MutantArrow;

/** Original Myriad Calamity GeckoLib renderer for Mutant Arrow heavy bone bolts. */
public class MutantArrowRenderer extends EntityRenderer<MutantArrow, MutantArrowRenderer.State> {
    public static final Identifier TEXTURE_LOCATION = MyriadCalamity.id("textures/entity/mutant_arrow.png");

    public static final class State extends EntityRenderState {
        float yaw;
        float pitch;
        float seconds;
        int clones;
        Vec3 deltaMovement = Vec3.ZERO;
    }

    public MutantArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(MutantArrow mutantArrow, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MutantArrow entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        state.pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        state.seconds = (entity.tickCount + partialTick) / 20.0F;
        state.clones = Math.max(1, entity.getClones());
        state.deltaMovement = entity.getDeltaMovement();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float yaw = state.yaw;
        float pitch = state.pitch;
        float seconds = state.seconds;
        int clones = state.clones;
        Vec3 deltaMovement = state.deltaMovement;
        int packedLight = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE_LOCATION), (entry, vertices) -> {
            PoseStack worldPose = new PoseStack();
            worldPose.last().set(entry);
            for (int i = 0; i < clones; ++i) {
                PoseStack modelSpace = new PoseStack();
                Vec3 trail = deltaMovement.scale(-0.1 * i);
                modelSpace.translate(trail.x, trail.y, trail.z);
                modelSpace.mulPose(Axis.YP.rotationDegrees(yaw));
                modelSpace.mulPose(Axis.XP.rotationDegrees(pitch));
                modelSpace.scale(1.05F, 1.05F, 1.05F);
                float alpha = Mth.clamp(1.0F - i * 0.08F, 0.15F, 1.0F);
                int color = (Math.round(alpha * 255.0F) << 24) | 0xFFFFFF;
                ZombossGeoRenderer.render("mutant_arrow", "mutant_arrow", "spin", seconds,
                    worldPose, modelSpace, vertices, null, packedLight, OverlayTexture.NO_OVERLAY, color,
                    null, 0.0F, 0.0F);
            }
        });
        super.submit(state, poseStack, collector, camera);
    }
}
