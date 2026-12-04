package net.xuwu.myriadcalamity.client;

import java.io.IOException;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Verifies the world-space camera basis and SubmitNodeCollector submission without creating an OpenGL context. */
public final class PixelFxViewTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkDirection(Matrix4f view, Vec3 axis, Vector3f expected) {
        Vector3f actual = view.transformDirection(new Vector3f((float) axis.x, (float) axis.y, (float) axis.z)).normalize();
        check(actual.distance(expected) < 1.0e-5F, "Billboard axis in view space: " + actual);
    }

    private static void verifyCameraCapture() {
        Vec3 anchor = new Vec3(25000000.375, 70.75, -24999989.125);
        for (int frame = 0; frame < 3; frame++) {
            Vec3 eye = new Vec3(25000000.25 + frame * .125, 65.25, -24999999.5 - frame);
            Matrix4f rotation = new Matrix4f().rotationZ(.71F).rotateY(.38F * (frame + 1));
            Camera camera = new Camera() {
                @Override
                public Vec3 position() { return eye; }

                @Override
                public Matrix4f getViewRotationMatrix(Matrix4f dest) { return dest.set(rotation); }
            };
            PixelFxView view = PixelFxView.capture(camera);
            check(view.position().equals(eye), "Camera position lost sub-block precision");
            Vector3f expected = new Matrix4f(rotation).transformPosition(anchor.subtract(eye).toVector3f());
            Vector3f actual = new Matrix4f(rotation).transformPosition(anchor.subtract(view.position()).toVector3f());
            check(actual.distance(expected) < 1.0e-5F, "Fixed world point shifted when the camera moved");
            checkDirection(rotation, view.right(), new Vector3f(1, 0, 0));
            checkDirection(rotation, view.up(), new Vector3f(0, 1, 0));
        }
    }

    private static void verifySnapshotIsolation() {
        Matrix4f viewRotation = new Matrix4f().rotateX(-.2F).rotateZ(.3F).rotateY(.7F);
        Matrix4f expectedView = new Matrix4f(viewRotation);
        Vec3 camera = new Vec3(25000000.25, 65.125, -24999999.625);
        PixelFxView view = PixelFxView.fromViewMatrix(viewRotation, camera);

        viewRotation.zero();
        check(view.position().equals(camera), "Camera position changed after capture");
        checkDirection(expectedView, view.right(), new Vector3f(1, 0, 0));
        checkDirection(expectedView, view.up(), new Vector3f(0, 1, 0));
    }

    private static ClassNode readClass(String file) throws IOException {
        try (var bytes = Objects.requireNonNull(PixelFxViewTest.class.getResourceAsStream(file), file)) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static void verifySubmittedBatches() throws IOException {
        String renderer = "net/minecraft/client/renderer/";
        boolean submitted = false;
        for (var method : readClass("PixelFxClient.class").methods) {
            for (var instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call)) continue;
                check(!call.owner.equals(renderer + "RenderBuffers") || !call.name.equals("bufferSource"),
                    "World FX uses the shared deferred entity buffer");
                if (call.owner.equals(renderer + "SubmitNodeCollector") && call.name.equals("submitCustomGeometry")) {
                    submitted = true;
                }
            }
        }
        check(submitted, "FX must submit custom geometry through SubmitNodeCollector");
    }

    public static void main(String[] args) throws IOException {
        verifyCameraCapture();
        verifySnapshotIsolation();
        verifySubmittedBatches();
        System.out.println("Pixel FX world-view and batch checks passed");
    }
}
