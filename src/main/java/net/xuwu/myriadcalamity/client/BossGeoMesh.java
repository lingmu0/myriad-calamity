package net.xuwu.myriadcalamity.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

/**
 * Bakes the existing Blockbench quads into GeckoLib bones. Keep their winding and per-face
 * UVs so the dragon's inverted glow shells and the dancer's two atlases share the old mesh.
 */
final class BossGeoMesh {
    private record Face(GeoQuad quad, boolean glow, boolean shell) {}

    private final GeoBone bone;
    private final Face[] faces;

    BossGeoMesh(String name, JsonArray data) {
        bone = new GeoBone(null, name, false, null, false, false);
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
                vertices[j] = new GeoVertex(new Vector3f(x, y, z), v.get(3).getAsFloat(), v.get(4).getAsFloat());
            }
            GeoQuad quad = new GeoQuad(vertices, new Vector3f(nx, ny, nz), Direction.getNearest(nx, ny, nz));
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
        bone.setPosX(x);
        bone.setPosY(y);
        bone.setPosZ(z);
        bone.setRotX(pitch);
        bone.setRotY(yaw);
        bone.setRotZ(roll);
        bone.setScaleX(scale[0]);
        bone.setScaleY(scale[1]);
        bone.setScaleZ(scale[2]);
        RenderUtils.prepMatrixForBone(pose, bone);
    }

    void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color,
              boolean shell, boolean showGlow) {
        for (Face face : faces) {
            if (face.shell != shell) continue;
            GeoQuad quad = face.quad;
            int faceLight = shell || face.glow && showGlow ? LightTexture.FULL_BRIGHT : light;
            Vector3f n = quad.normal();
            for (GeoVertex vertex : quad.vertices()) {
                Vector3f p = vertex.position();
                buffer.vertex(pose.last().pose(), p.x, p.y, p.z).color(color).uv(vertex.texU(), vertex.texV())
                    .overlayCoords(overlay).uv2(faceLight).normal(pose.last().normal(), n.x, n.y, n.z).endVertex();
            }
        }
    }
}
