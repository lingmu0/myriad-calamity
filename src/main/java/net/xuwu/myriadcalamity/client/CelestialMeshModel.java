package net.xuwu.myriadcalamity.client;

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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Articulated Free-Model mesh renderer for all 8 v7 Cartoon-MC Celestial Champion assets.
 *
 * Features:
 *   - Supports both cuboid and 4-sided crystal Mesh geometry exported from Blockbench (`mesh/<id>.json`).
 *   - Samples GeckoLib `.animation.json` clips via `BossGeoAnimations` with smooth `AnimationPlayback` cross-fading.
 *   - Separates opaque (`entityCutoutNoCull`) and translucent (`entityTranslucent`) passes cleanly with per-face glow light.
 *   - Supports hiding preview bones (`shader_head_preview`) and capturing animated bone anchor matrices (`head_anchor`).
 */
final class CelestialMeshModel {
    private static final Map<String, CelestialMeshModel> CACHE = new HashMap<>();
    private static ResourceManager cachedResources;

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

        float[] position = {0, 0, 0};
        float[] rotation = {0, 0, 0};
        float[] scale = {1, 1, 1};

        Bone(JsonObject data) {
            this.name = data.get("name").getAsString();
            this.pivot = readFloatArray(data.getAsJsonArray("pivot"));
            this.baseRotation = readFloatArray(data.getAsJsonArray("rotation"));
            this.geoBone = new GeoBone(null, this.name, false, null, false, false);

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
                        new Vector3f(v.get(0).getAsFloat() / 16.0F, v.get(1).getAsFloat() / 16.0F, v.get(2).getAsFloat() / 16.0F),
                        v.get(3).getAsFloat(),
                        v.get(4).getAsFloat()
                    );
                }
                GeoQuad quad = new GeoQuad(gv, new Vector3f(nx, ny, nz), Direction.getNearest(nx, ny, nz));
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

    /**
     * Animates and renders this mesh model in standard Minecraft entity Y-UP world space.
     *
     * @param ownerKey        entity key for per-entity `AnimationPlayback` cross-fading (nullable to skip blending)
     * @param clipKey         unique state+clip key for cross-fade detection
     * @param clipName        GeckoLib animation clip name
     * @param clipSeconds     local playback seconds inside the clip
     * @param clockTicks      monotonic entity tick clock (tickCount + partialTick) for smooth blending
     * @param blendTicks      cross-fade duration in ticks (0 = snap immediately)
     * @param poseStack       world/camera pose stack positioned at the entity's feet
     * @param bodyYaw         entity body yaw in degrees (0 = South/+Z)
     * @param uniformScale    uniform entity visual scale
     * @param buffers         render buffers
     * @param texture         128x128 atlas texture
     * @param packedLight     world lightmap
     * @param overlay         hurt/white overlay
     * @param color           ARGB tint color
     * @param forceTranslucent if true, renders all faces in translucent pass (e.g. spectral Gestalts)
     * @param skipBone        optional bone name to hide completely (e.g. `"shader_head_preview"`)
     * @param captureBone     optional bone name whose animated camera-space matrix is returned (e.g. `"head_anchor"`)
     * @return captured camera-space `Matrix4f` of `captureBone`, or null if not requested/found
     */
    @Nullable
    Matrix4f render(@Nullable Object ownerKey, String clipKey, String clipName, float clipSeconds,
                    float clockTicks, float blendTicks,
                    PoseStack poseStack, float bodyYaw, float uniformScale,
                    MultiBufferSource buffers, ResourceLocation texture,
                    int packedLight, int overlay, int color,
                    boolean forceTranslucent,
                    @Nullable String skipBone, @Nullable String captureBone) {
        applyAnimation(ownerKey, clipKey, clipName, clipSeconds, clockTicks, blendTicks);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-uniformScale, -uniformScale, uniformScale);

        Matrix4f[] captured = captureBone != null ? new Matrix4f[1] : null;

        if (forceTranslucent) {
            VertexConsumer transBuf = buffers.getBuffer(RenderType.entityTranslucent(texture));
            for (Bone root : roots) {
                renderBone(root, poseStack, transBuf, packedLight, overlay, color,
                    true, true, skipBone, captureBone, captured);
            }
        } else {
            VertexConsumer opaqueBuf = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            for (Bone root : roots) {
                renderBone(root, poseStack, opaqueBuf, packedLight, overlay, color,
                    true, false, skipBone, captureBone, captured);
            }
            if (anyTranslucent && ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
                VertexConsumer transBuf = buffers.getBuffer(RenderType.entityTranslucent(texture));
                for (Bone root : roots) {
                    renderBone(root, poseStack, transBuf, packedLight, overlay, color,
                        false, true, skipBone, null, null);
                }
            }
        }

        poseStack.popPose();
        return captured != null ? captured[0] : null;
    }

    /**
     * Renders directly inside a `LivingEntityRenderer` / `PlayerRenderer` layer PoseStack,
     * which has ALREADY applied vanilla's `scale(-1, -1, 1)` Y-down space (matching `BossGeoMesh` directly).
     */
    void renderInLivingModelSpace(String clipName, float clipSeconds,
                                  PoseStack poseStack, float uniformScale,
                                  MultiBufferSource buffers, ResourceLocation texture,
                                  int packedLight, int overlay, int color) {
        applyAnimation(null, clipName, clipName, clipSeconds, 0.0F, 0.0F);
        poseStack.pushPose();
        if (uniformScale != 1.0F) {
            poseStack.scale(uniformScale, uniformScale, uniformScale);
        }
        VertexConsumer opaqueBuf = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        for (Bone root : roots) {
            renderBone(root, poseStack, opaqueBuf, packedLight, overlay, color,
                true, false, null, null, null);
        }
        poseStack.popPose();
    }

    private void applyAnimation(@Nullable Object ownerKey, String clipKey, String clipName,
                                float clipSeconds, float clockTicks, float blendTicks) {
        BossGeoAnimations.Clip clip = clips.get(clipName);
        if (clip == null) {
            for (Bone b : bones.values()) {
                b.position = new float[]{0, 0, 0};
                b.rotation = new float[]{0, 0, 0};
                b.scale = new float[]{1, 1, 1};
            }
            return;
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
            // Always update AnimationPlayback even when blendTicks == 0 so displayed pose & clock stay live
            // and subsequent transitions (e.g. spawn -> idle) blend smoothly instead of hard-snapping!
            resolved = playbacks.computeIfAbsent(ownerKey, ignored -> new AnimationPlayback())
                .apply(clipKey, clockTicks, Math.max(0.0F, blendTicks), sampled);
        } else {
            resolved = sampled;
        }

        for (Bone b : bones.values()) {
            AnimationPlayback.Pose p = resolved.get(b.name);
            if (p != null) {
                b.position = p.position();
                b.rotation = p.rotation();
                b.scale = p.scale();
            }
        }
    }

    private void renderBone(Bone bone, PoseStack pose, VertexConsumer buffer,
                            int packedLight, int overlay, int color,
                            boolean drawOpaque, boolean drawTranslucent,
                            @Nullable String skipBone, @Nullable String captureBone,
                            @Nullable Matrix4f[] capturedOut) {
        if (skipBone != null && skipBone.equals(bone.name)) return;

        pose.pushPose();
        applyBoneTransform(bone, pose);

        if (capturedOut != null && captureBone != null && captureBone.equals(bone.name)) {
            capturedOut[0] = new Matrix4f(pose.last().pose());
        }

        boolean shouldDraw = (drawOpaque && bone.hasOpaque) || (drawTranslucent && bone.hasTranslucent);
        if (shouldDraw) {
            PoseStack.Pose last = pose.last();
            for (Face face : bone.faces) {
                if (face.translucent ? !drawTranslucent : !drawOpaque) continue;
                int faceLight = face.glow ? LightTexture.FULL_BRIGHT : packedLight;
                GeoQuad quad = face.quad;
                Vector3f n = quad.normal();
                for (GeoVertex v : quad.vertices()) {
                    Vector3f p = v.position();
                    buffer.addVertex(last, p.x, p.y, p.z)
                        .setColor(color)
                        .setUv(v.texU(), v.texV())
                        .setOverlay(overlay)
                        .setLight(faceLight)
                        .setNormal(last, n.x, n.y, n.z);
                }
            }
        }

        for (Bone child : bone.children) {
            renderBone(child, pose, buffer, packedLight, overlay, color,
                drawOpaque, drawTranslucent, skipBone, captureBone, capturedOut);
        }
        pose.popPose();
    }

    private static void applyBoneTransform(Bone bone, PoseStack pose) {
        GeoBone gb = bone.geoBone;
        gb.setPosX(-(bone.pivot[0] + bone.position[0]));
        gb.setPosY(bone.pivot[1] + bone.position[1]);
        gb.setPosZ(bone.pivot[2] + bone.position[2]);
        gb.setRotX((bone.baseRotation[0] + bone.rotation[0]) * Mth.DEG_TO_RAD);
        gb.setRotY((bone.baseRotation[1] + bone.rotation[1]) * Mth.DEG_TO_RAD);
        gb.setRotZ((bone.baseRotation[2] + bone.rotation[2]) * Mth.DEG_TO_RAD);
        gb.setScaleX(bone.scale[0]);
        gb.setScaleY(bone.scale[1]);
        gb.setScaleZ(bone.scale[2]);
        RenderUtil.prepMatrixForBone(pose, gb);
    }
}
