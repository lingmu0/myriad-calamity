package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Verifies the world-space transform and draw lifetime without creating an OpenGL context. */
public final class PixelFxViewTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkDirection(Matrix4f view, Vec3 axis, Vector3f expected) {
        Vector3f actual = view.transformDirection(new Vector3f((float) axis.x, (float) axis.y, (float) axis.z)).normalize();
        check(actual.distance(expected) < 1.0e-5F, "Billboard axis in view space: " + actual);
    }

    private static Matrix4f stackMatrix() {
        return RenderSystem.getModelViewStack().last().pose();
    }

    private static void verifyStageCapture() {
        Vec3 anchor = new Vec3(25000000.375, 70.75, -24999989.125);
        Matrix4f activeProjection = new Matrix4f().perspective(1.3F, 1.8F, .1F, 90F);
        RenderSystem.setProjectionMatrix(activeProjection, VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4f base = new Matrix4f().translation(.1F, -.2F, .3F);
        stackMatrix().set(base);
        RenderSystem.applyModelViewMatrix();
        for (int frame = 0; frame < 3; frame++) {
            Vec3 eye = new Vec3(25000000.25 + frame * .125, 65.25, -24999999.5 - frame);
            Camera camera = new Camera() {
                @Override
                public Vec3 getPosition() { return eye; }
            };
            Matrix4f rotation = new Matrix4f().rotationZ(.71F).rotateY(.38F * (frame + 1));
            PoseStack levelPose = new PoseStack();
            levelPose.last().pose().set(rotation);
            var event = new RenderLevelStageEvent(null, null, levelPose, new Matrix4f(), 0, 0, camera, null);
            PixelFxView view = PixelFxView.capture(event);
            Vector3f expected = new Matrix4f(base).mul(rotation).transformPosition(anchor.subtract(eye).toVector3f());
            Vector3f actual = view.pose().pose().transformPosition(anchor.subtract(view.position()).toVector3f());
            view.modelView().transformPosition(actual);
            check(actual.distance(expected) < 1.0e-5F, "Fixed world point shifted when the camera moved");
            check(view.projection().equals(activeProjection), "Lost the active shader projection");
        }
    }

    private static void verifyDraw() {
        PoseStack.Pose vertexPose = new PoseStack().last();
        vertexPose.pose().rotateZ(.3F).rotateY(.7F);
        vertexPose.pose().normal(vertexPose.normal());
        Matrix4f model = new Matrix4f().translation(.1F, -.2F, 0).rotateX(-.2F);
        Matrix4f projection = new Matrix4f().perspective(1.2F, 1.5F, .1F, 120F);
        Vec3 camera = new Vec3(25000000.25, 65.125, -24999999.625);
        PixelFxView view = PixelFxView.snapshot(vertexPose, model, projection, VertexSorting.DISTANCE_TO_ORIGIN, camera);

        Matrix4f cpu = new Matrix4f(vertexPose.pose());
        Matrix3f normal = new Matrix3f(vertexPose.normal());
        Matrix4f gpu = new Matrix4f(model);
        Matrix4f cameraProjection = new Matrix4f(projection);
        Matrix4f worldView = new Matrix4f(gpu).mul(cpu);
        vertexPose.pose().translate(31, -19, 4);
        vertexPose.normal().zero();
        model.zero();
        projection.zero();
        check(view.pose().pose().equals(cpu) && view.pose().normal().equals(normal), "Vertex transforms changed after capture");
        check(view.position().equals(camera), "Camera position lost sub-block precision");
        checkDirection(worldView, view.right(), new Vector3f(1, 0, 0));
        checkDirection(worldView, view.up(), new Vector3f(0, 1, 0));

        Matrix4f otherProjection = new Matrix4f().ortho(-3, 7, -2, 2, .1F, 100F);
        RuntimeException interrupted = new RuntimeException("interrupted batch");
        for (int hit = 1; hit <= 8; hit++) {
            // A renderer can apply a matrix to the shader, then edit the stack again without applying it.
            Matrix4f applied = new Matrix4f().translation(hit * 3, 2, -1);
            Matrix4f pending = new Matrix4f(applied).rotateY(hit * .1F);
            stackMatrix().set(applied);
            RenderSystem.applyModelViewMatrix();
            stackMatrix().set(pending);
            RenderSystem.setProjectionMatrix(otherProjection, VertexSorting.ORTHOGRAPHIC_Z);
            boolean fail = (hit & 1) != 0;
            try {
                view.draw(() -> {
                    check(RenderSystem.getModelViewMatrix().equals(gpu) && stackMatrix().equals(gpu), "FX inherits attack transform");
                    check(RenderSystem.getProjectionMatrix().equals(cameraProjection), "FX inherits attack projection");
                    check(RenderSystem.getVertexSorting() == VertexSorting.DISTANCE_TO_ORIGIN, "Wrong FX sorting");
                    if (fail) throw interrupted;
                });
                check(!fail, "Batch exception swallowed");
            } catch (RuntimeException e) {
                if (!fail || e != interrupted) throw e;
            }
            check(RenderSystem.getModelViewMatrix().equals(applied), "Previous applied matrix lost");
            check(stackMatrix().equals(pending), "Unapplied stack entry lost");
            check(RenderSystem.getProjectionMatrix().equals(otherProjection), "Previous projection lost");
            check(RenderSystem.getVertexSorting() == VertexSorting.ORTHOGRAPHIC_Z, "Previous sorting lost");
        }
    }

    private static ClassNode readClass(String file) throws IOException {
        try (var bytes = Objects.requireNonNull(PixelFxViewTest.class.getResourceAsStream(file), file)) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static void verifyImmediateBatches() throws IOException {
        // Oculus replaces RenderBuffers.bufferSource() and ignores its per-type flush.
        String renderer = "net/minecraft/client/renderer/";
        boolean immediate = false;
        boolean flushed = false;
        for (String file : new String[] {"PixelFxClient.class", "PixelFxClient$Batches.class"}) {
            for (var method : readClass(file).methods) {
                for (var instruction : method.instructions) {
                    if (!(instruction instanceof MethodInsnNode call)) continue;
                    check(!call.owner.equals(renderer + "RenderBuffers") || !call.name.equals("bufferSource"),
                        "World FX uses the shared deferred entity buffer");
                    if (call.owner.equals(renderer + "MultiBufferSource") && call.name.equals("immediate")) immediate = true;
                    if (call.owner.equals(renderer + "MultiBufferSource$BufferSource") && call.name.equals("endBatch")
                            && call.desc.equals("()V")) flushed = true;
                }
            }
        }
        check(immediate && flushed, "FX must submit the private batch before restoring the frame view");
    }

    public static void main(String[] args) throws IOException {
        RenderSystem.initRenderThread();
        verifyStageCapture();
        verifyDraw();
        verifyImmediateBatches();
        System.out.println("Pixel FX world-view and batch checks passed");
    }
}
