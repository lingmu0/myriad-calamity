package net.xuwu.myriadcalamity.client;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Articulated Free-Model mesh renderer for all 8 v7 Cartoon-MC Celestial Champion assets on 26.1.2 / GeckoLib 5.
 * Computes immutable per-frame pose snapshots during extractRenderState so SubmitNodeCollector draws are frame-safe.
 */
final class CelestialMeshModel {
    private static final Map<String, CelestialMeshModel> CACHE = new HashMap<>();
    private static ResourceManager cachedResources;
    private static final float[] ZERO3 = {0.0F, 0.0F, 0.0F};
    private static final float[] ONE3 = {1.0F, 1.0F, 1.0F};

    private record Face(GeoQuad quad, boolean glow, boolean translucent) {}

    private static final class Bone {
        final String name;
        final float[] pivot;
        final float[] baseRotation;
        final GeoBone geoBone;
        final Face[] faces;
        final boolean hasOpaque;
        final boolean hasTranslucent;
        final List<Bone> children = new ArrayList<>();

        Bone(JsonObject data) {
            this.name = data.get("name").getAsString();
            this.pivot = readFloatArray(data.getAsJsonArray("pivot"));
            this.baseRotation = readFloatArray(data.getAsJsonArray("rotation"));
            this.geoBone = new CuboidGeoBone(null, this.name, new GeoBone[0], new GeoCube[0], new GeoLocator[0], 0, 0, 0, 0, 0, 0);

            JsonArray faceArr = data.getAsJsonArray("faces");
            this.faces = new Face[faceArr.size()];
            boolean opaque = false;
            boolean trans = false;
            int idx = 0;
            for (JsonElement elem : faceArr) {
                JsonObject fo = elem.getAsJsonObject();
                JsonArray normal = fo.getAsJsonArray("n");
                float nx = normal.get(0).getAsFloat();
                float ny = normal.get(1).getAsFloat();
                float nz = normal.get(2).getAsFloat();
                JsonArray verts = fo.getAsJsonArray("v");
                GeoVertex[] gv = new GeoVertex[4];
                for (int j = 0; j < 4; j++) {
                    JsonArray v = verts.get(j).getAsJsonArray();
                    gv[j] = new GeoVertex(
                        v.get(0).getAsFloat() / 16.0F,
                        v.get(1).getAsFloat() / 16.0F,
                        v.get(2).getAsFloat() / 16.0F,
                        v.get(3).getAsFloat(),
                        v.get(4).getAsFloat()
                    );
                }
                GeoQuad quad = new GeoQuad(gv, nx, ny, nz, Direction.getApproximateNearest(nx, ny, nz));
                boolean glow = fo.has("glow") && fo.get("glow").getAsBoolean();
                boolean translucent = fo.has("translucent") && fo.get("translucent").getAsBoolean();
                if (translucent) trans = true;
                else opaque = true;
                this.faces[idx++] = new Face(quad, glow, translucent);
            }
            this.hasOpaque = opaque;
            this.hasTranslucent = trans;
        }
    }

    record SampledFrame(Map<String, AnimationPlayback.Pose> poses, @Nullable Matrix4f capturedBoneLocal) {}

    private final List<Bone> roots = new ArrayList<>();
    private final Map<String, Bone> bones = new HashMap<>();
    private final BossGeoAnimations clips;
    private final Map<Object, AnimationPlayback> playbacks = new WeakHashMap<>();
    private final boolean anyTranslucent;

    private CelestialMeshModel(ResourceManager resources, String modelId) {
        this.clips = new BossGeoAnimations(modelId);
        JsonObject rootJson = loadJson(resources, "mesh/" + modelId + ".json");
        boolean foundTrans = false;
        for (JsonElement elem : rootJson.getAsJsonArray("bones")) {
            Bone root = parseBone(elem.getAsJsonObject());
            roots.add(root);
            if (subtreeHasTranslucent(root)) foundTrans = true;
        }
        this.anyTranslucent = foundTrans;
    }

    static CelestialMeshModel get(String modelId) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        if (rm != cachedResources) {
            CACHE.clear();
            cachedResources = rm;
        }
        return CACHE.computeIfAbsent(modelId, id -> new CelestialMeshModel(rm, id));
    }

    private Bone parseBone(JsonObject data) {
        Bone bone = new Bone(data);
        bones.put(bone.name, bone);
        for (JsonElement child : data.getAsJsonArray("children")) {
            bone.children.add(parseBone(child.getAsJsonObject()));
        }
        return bone;
    }

    private static boolean subtreeHasTranslucent(Bone b) {
        if (b.hasTranslucent) return true;
        for (Bone c : b.children) {
            if (subtreeHasTranslucent(c)) return true;
        }
        return false;
    }

    private static JsonObject loadJson(ResourceManager resources, String path) {
        try (var stream = resources.getResourceOrThrow(MyriadCalamity.id(path)).open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load Celestial mesh asset: " + path, ex);
        }
    }

    private static float[] readFloatArray(JsonArray arr) {
        float[] out = new float[arr.size()];
        for (int i = 0; i < out.length; i++) out[i] = arr.get(i).getAsFloat();
        return out;
    }

    /** Samples an immutable per-frame pose map (and optional entity-local bone matrix) during extractRenderState. */
    SampledFrame sampleFrame(@Nullable Object ownerKey, String clipKey, String clipName,
                             float clipSeconds, float clockTicks, float blendTicks,
                             float bodyYaw, float uniformScale, @Nullable String captureBone) {
        Map<String, AnimationPlayback.Pose> resolved = samplePoseMap(ownerKey, clipKey, clipName, clipSeconds, clockTicks, blendTicks);
        Matrix4f captured = null;
        if (captureBone != null) {
            PoseStack local = new PoseStack();
            local.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            local.scale(-uniformScale, -uniformScale, uniformScale);
            Matrix4f[] out = new Matrix4f[1];
            for (Bone root : roots) {
                captureBoneMatrix(root, resolved, local, captureBone, out);
            }
            captured = out[0];
        }
        return new SampledFrame(resolved, captured);
    }

    private void captureBoneMatrix(Bone bone, Map<String, AnimationPlayback.Pose> poses, PoseStack pose,
                                   String captureBone, Matrix4f[] out) {
        if (out[0] != null) return;
        pose.pushPose();
        applyBoneTransform(bone, poses.get(bone.name), pose);
        if (captureBone.equals(bone.name)) {
            out[0] = new Matrix4f(pose.last().pose());
            pose.popPose();
            return;
        }
        for (Bone child : bone.children) {
            captureBoneMatrix(child, poses, pose, captureBone, out);
        }
        pose.popPose();
    }

    private Map<String, AnimationPlayback.Pose> samplePoseMap(@Nullable Object ownerKey, String clipKey, String clipName,
                                                              float clipSeconds, float clockTicks, float blendTicks) {
        BossGeoAnimations.Clip clip = clips.get(clipName);
        if (clip == null) {
            return Map.of();
        }
        float len = Math.max(1.0E-4F, clip.length());
        float sampleTime = clip.loop()
            ? ((clipSeconds % len) + len) % len
            : Mth.clamp(clipSeconds, 0.0F, len);

        Map<String, AnimationPlayback.Pose> sampled = new HashMap<>(bones.size());
        for (Bone b : bones.values()) {
            sampled.put(b.name, clip.sample(b.name, sampleTime));
        }

        Map<String, AnimationPlayback.Pose> resolved;
        if (ownerKey != null) {
            resolved = playbacks.computeIfAbsent(ownerKey, ignored -> new AnimationPlayback())
                .apply(clipKey, clockTicks, Math.max(0.0F, blendTicks), sampled);
        } else {
            resolved = sampled;
        }
        return Map.copyOf(resolved);
    }

    /** Submits this mesh into 26.1.2 SubmitNodeCollector in standard entity Y-UP world space. */
    void submit(Map<String, AnimationPlayback.Pose> poses, PoseStack poseStack, float bodyYaw, float uniformScale,
                SubmitNodeCollector collector, Identifier texture, int packedLight, int overlay, int color,
                boolean forceTranslucent, @Nullable String skipBone) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-uniformScale, -uniformScale, uniformScale);

        if (forceTranslucent) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (entry, vc) -> {
                PoseStack drawPose = new PoseStack();
                drawPose.last().set(entry);
                for (Bone root : roots) {
                    renderBone(root, poses, drawPose, vc, packedLight, overlay, color, true, true, skipBone);
                }
            });
        } else {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (entry, vc) -> {
                PoseStack drawPose = new PoseStack();
                drawPose.last().set(entry);
                for (Bone root : roots) {
                    renderBone(root, poses, drawPose, vc, packedLight, overlay, color, true, false, skipBone);
                }
            });
            if (anyTranslucent && ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
                collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (entry, vc) -> {
                    PoseStack drawPose = new PoseStack();
                    drawPose.last().set(entry);
                    for (Bone root : roots) {
                        renderBone(root, poses, drawPose, vc, packedLight, overlay, color, false, true, skipBone);
                    }
                });
            }
        }
        poseStack.popPose();
    }

    /** Submits directly inside a LivingEntityRenderer / AvatarRenderer RenderLayer (already in Y-down space). */
    void submitInLivingModelSpace(String clipName, float clipSeconds, PoseStack poseStack, float uniformScale,
                                  SubmitNodeCollector collector, Identifier texture, int packedLight, int overlay, int color) {
        Map<String, AnimationPlayback.Pose> poses = samplePoseMap(null, clipName, clipName, clipSeconds, 0.0F, 0.0F);
        poseStack.pushPose();
        if (uniformScale != 1.0F) {
            poseStack.scale(uniformScale, uniformScale, uniformScale);
        }
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (entry, vc) -> {
            PoseStack drawPose = new PoseStack();
            drawPose.last().set(entry);
            for (Bone root : roots) {
                renderBone(root, poses, drawPose, vc, packedLight, overlay, color, true, false, null);
            }
        });
        poseStack.popPose();
    }

    private void renderBone(Bone bone, Map<String, AnimationPlayback.Pose> poses, PoseStack pose, VertexConsumer buffer,
                            int packedLight, int overlay, int color,
                            boolean drawOpaque, boolean drawTranslucent, @Nullable String skipBone) {
        if (skipBone != null && skipBone.equals(bone.name)) return;

        pose.pushPose();
        applyBoneTransform(bone, poses.get(bone.name), pose);

        boolean shouldDraw = (drawOpaque && bone.hasOpaque) || (drawTranslucent && bone.hasTranslucent);
        if (shouldDraw) {
            PoseStack.Pose last = pose.last();
            Vector3f normalScratch = new Vector3f();
            for (Face face : bone.faces) {
                if (face.translucent ? !drawTranslucent : !drawOpaque) continue;
                int faceLight = face.glow ? LightCoordsUtil.FULL_BRIGHT : packedLight;
                GeoQuad quad = face.quad;
                Vector3f n = last.transformNormal(quad.normalX(), quad.normalY(), quad.normalZ(), normalScratch);
                quad.render(last.pose(), n, buffer, faceLight, overlay, color);
            }
        }

        for (Bone child : bone.children) {
            renderBone(child, poses, pose, buffer, packedLight, overlay, color, drawOpaque, drawTranslucent, skipBone);
        }
        pose.popPose();
    }

    private static void applyBoneTransform(Bone bone, @Nullable AnimationPlayback.Pose animPose, PoseStack pose) {
        float[] pos = animPose != null ? animPose.position() : ZERO3;
        float[] rot = animPose != null ? animPose.rotation() : ZERO3;
        float[] scl = animPose != null ? animPose.scale() : ONE3;
        float x = -(bone.pivot[0] + pos[0]);
        float y = bone.pivot[1] + pos[1];
        float z = bone.pivot[2] + pos[2];
        float pitch = (bone.baseRotation[0] + rot[0]) * Mth.DEG_TO_RAD;
        float yaw = (bone.baseRotation[1] + rot[1]) * Mth.DEG_TO_RAD;
        float roll = (bone.baseRotation[2] + rot[2]) * Mth.DEG_TO_RAD;
        BoneSnapshot snapshot = BoneSnapshot.create(bone.geoBone)
            .setTranslation(x, y, z)
            .setRotation(pitch, yaw, roll)
            .setScale(scl[0], scl[1], scl[2]);
        snapshot.translate(pose);
        snapshot.rotate(pose);
        snapshot.scale(pose);
    }
}
