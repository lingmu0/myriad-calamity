package net.xuwu.myriadcalamity.client;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The world-space camera basis for one level render extraction, preserving double-precision camera coordinates. */
record PixelFxView(Vec3 position, Vec3 right, Vec3 up) {
    static PixelFxView capture(Camera camera) {
        return fromViewMatrix(camera.getViewRotationMatrix(new Matrix4f()), camera.position());
    }

    static PixelFxView fromViewMatrix(Matrix4f viewRotation, Vec3 position) {
        Matrix4f cameraToWorld = new Matrix4f(viewRotation).invertAffine();
        Vec3 right = new Vec3(cameraToWorld.transformDirection(new Vector3f(1, 0, 0)).normalize());
        Vec3 up = new Vec3(cameraToWorld.transformDirection(new Vector3f(0, 1, 0)).normalize());
        return new PixelFxView(new Vec3(position.x, position.y, position.z), right, up);
    }
}
