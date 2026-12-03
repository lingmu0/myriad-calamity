package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The world view for one level render, captured before entity and particle callbacks. */
record PixelFxView(PoseStack.Pose pose, Matrix4f modelView, Matrix4f projection, VertexSorting sorting,
                   Vec3 position, Vec3 right, Vec3 up) {
    static PixelFxView capture(RenderLevelStageEvent event) {
        // After the sky, LevelRenderer multiplies the world view into the global stack for
        // entities and particles. Their CPU-side pose starts at identity.
        Matrix4f entityView = new Matrix4f(RenderSystem.getModelViewStack()).mul(event.getModelViewMatrix());
        return snapshot(event.getPoseStack().last(), entityView,
            RenderSystem.getProjectionMatrix(), RenderSystem.getVertexSorting(), event.getCamera().getPosition());
    }

    static PixelFxView snapshot(PoseStack.Pose vertexPose, Matrix4f modelView, Matrix4f projection,
                                VertexSorting sorting, Vec3 position) {
        PoseStack.Pose pose = vertexPose.copy();
        Matrix4f cameraToWorld = new Matrix4f(modelView).mul(pose.pose()).invertAffine();
        Vec3 right = new Vec3(cameraToWorld.transformDirection(new Vector3f(1, 0, 0)).normalize());
        Vec3 up = new Vec3(cameraToWorld.transformDirection(new Vector3f(0, 1, 0)).normalize());
        return new PixelFxView(pose, new Matrix4f(modelView), new Matrix4f(projection), sorting,
            new Vec3(position.x, position.y, position.z), right, up);
    }

    void draw(Runnable batch) {
        Matrix4f previousView = RenderSystem.getModelViewMatrix();
        Matrix4f previousProjection = RenderSystem.getProjectionMatrix();
        VertexSorting previousSorting = RenderSystem.getVertexSorting();
        var stack = RenderSystem.getModelViewStack();
        if (modelView.equals(previousView) && modelView.equals(stack)
                && projection.equals(previousProjection) && sorting == previousSorting) {
            batch.run();
            return;
        }

        stack.pushMatrix();
        try {
            stack.set(modelView);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            batch.run();
        } finally {
            // A caller can have unapplied edits on its stack. Restore the last uploaded
            // matrix before uncovering the caller's stack entry.
            stack.set(previousView);
            RenderSystem.applyModelViewMatrix();
            stack.popMatrix();
            RenderSystem.setProjectionMatrix(previousProjection, previousSorting);
        }
    }
}
