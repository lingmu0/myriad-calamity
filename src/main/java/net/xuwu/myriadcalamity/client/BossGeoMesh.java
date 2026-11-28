package net.xuwu.myriadcalamity.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;

/**
 * Bakes the existing Blockbench quads into GeckoLib bones. Keep their winding and per-face
 * UVs so the dragon's inverted glow shells and the dancer's two atlases share the old mesh.
 */
final class BossGeoMesh {
    private record Face(GeoQuad quad, boolean glow, boolean shell) {}

    private final GeoBone bone;
    private final Face[] faces;

    BossGeoMesh(String name, JsonArray data) {
        bone = new CuboidGeoBone(null, name, new GeoBone[0], new GeoCube[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0);
        faces = new Face[data.size()];
        int i = 0;
        for (JsonElement element : data) {
            JsonObject face = element.getAsJsonObject();
            JsonArray normal = face.getAsJsonArray("n");
            float nx = normal.get(0).getAsFloat();
            float ny = normal.get(1).getAsFloat();
            float nz = normal.get(2).getAsFloat();
            GeoVertex[] vertices = new GeoVertex[4];
            for (int j = 0; j < vertices.length; j++) {
                JsonArray v = face.getAsJsonArray("v").get(j).getAsJsonArray();
                float x = v.get(0).getAsFloat() / 16;
                float y = v.get(1).getAsFloat() / 16;
                float z = v.get(2).getAsFloat() / 16;
                vertices[j] = new GeoVertex(x, y, z, v.get(3).getAsFloat(), v.get(4).getAsFloat());
            }
            GeoQuad quad = new GeoQuad(vertices, nx, ny, nz, Direction.getApproximateNearest(nx, ny, nz));
            faces[i++] = new Face(quad, face.has("glow") && face.get("glow").getAsBoolean(),
                face.has("shell") && face.get("shell").getAsBoolean());
        }
    }

    void transform(PoseStack pose, float[] pivot, float[] base, float[] position, float[] rotation, float[] scale) {
        float x = -(pivot[0] + position[0]);
        float y = pivot[1] + position[1];
        float z = pivot[2] + position[2];
        float pitch = (base[0] + rotation[0]) * Mth.DEG_TO_RAD;
        float yaw = (base[1] + rotation[1]) * Mth.DEG_TO_RAD;
        float roll = (base[2] + rotation[2]) * Mth.DEG_TO_RAD;
        BoneSnapshot snapshot = BoneSnapshot.create(bone).setTranslation(x, y, z)
            .setRotation(pitch, yaw, roll).setScale(scale[0], scale[1], scale[2]);
        snapshot.translate(pose);
        snapshot.rotate(pose);
        snapshot.scale(pose);
    }

    void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color,
              boolean shell, boolean showGlow) {
        for (Face face : faces) {
            if (face.shell != shell) continue;
            GeoQuad quad = face.quad;
            int faceLight = shell || face.glow && showGlow ? 15728880 : light;
            Vector3f normal = pose.last().transformNormal(quad.normalX(), quad.normalY(), quad.normalZ(), new Vector3f());
            quad.render(pose.last().pose(), normal, buffer, faceLight, overlay, color);
        }
    }
}
