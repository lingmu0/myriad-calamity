package net.xuwu.myriadcalamity.mutant.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.client.ZombossGeoRenderer;
import net.xuwu.myriadcalamity.mutant.world.entity.MutantSkeletonBodyPart;

/** Original Myriad Calamity GeckoLib renderer for shattered Mutant Skeleton bone parts. */
public class BodyPartRenderer extends EntityRenderer<MutantSkeletonBodyPart, BodyPartRenderer.State> {
    public static final Identifier TEXTURE_LOCATION = Identifier.fromNamespaceAndPath(MyriadCalamity.ID, "textures/entity/mutant_skeleton_parts.png");

    public static final class State extends EntityRenderState {
        float yRot;
        float xRot;
        int part;
    }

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
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MutantSkeletonBodyPart entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
        state.part = entity.getPart();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float yRot = state.yRot;
        float xRot = state.xRot;
        String bone = boneForPart(state.part);
        int packedLight = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE_LOCATION), (entry, vertices) -> {
            PoseStack worldPose = new PoseStack();
            worldPose.last().set(entry);
            PoseStack modelSpace = new PoseStack();
            modelSpace.translate(0.0F, 0.24F, 0.0F);
            modelSpace.mulPose(Axis.YP.rotationDegrees(yRot));
            modelSpace.mulPose(Axis.XP.rotationDegrees(xRot));
            modelSpace.scale(1.1F, 1.1F, 1.1F);
            ZombossGeoRenderer.render("mutant_skeleton_parts", "mutant_skeleton_parts", "rest", 0.0F,
                worldPose, modelSpace, vertices, null, packedLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                bone, 0.0F, 0.0F);
        });
        super.submit(state, poseStack, collector, camera);
    }
}
