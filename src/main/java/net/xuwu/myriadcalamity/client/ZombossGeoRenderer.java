package net.xuwu.myriadcalamity.client;

import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.EasingState;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.jspecify.annotations.Nullable;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Renders native Blockbench GeckoLib (.geo.json + .animation.json) models via GeckoLibResources,
 * with exact per-quad UV-interpolating arena boundary clipping when rendering Zomboss parts.
 */
public final class ZombossGeoRenderer {
    private static final Map<Identifier, BakedAnimations> LAST_BAKED = new HashMap<>();
    private static final Map<Identifier, Map<String, TrackClip>> CLIP_CACHE = new HashMap<>();
    private static final Map<Object, AnimationPlayback> PLAYBACKS = new WeakHashMap<>();

    private ZombossGeoRenderer() {}

    public static boolean render(String geoPath, String animPath, String clipName, float seconds,
                                 PoseStack worldPose, PoseStack modelSpace, VertexConsumer buffer,
                                 AABB localRoomClip, int overlay, int color) {
        return render(null, null, 0.0F, 0.0F, geoPath, animPath, clipName, seconds, worldPose, modelSpace, buffer,
            localRoomClip, LightCoordsUtil.FULL_BRIGHT, overlay, color, null, 0.0F, 0.0F);
    }

    public static boolean render(String geoPath, String animPath, String clipName, float seconds,
                                 PoseStack worldPose, PoseStack modelSpace, VertexConsumer buffer,
                                 AABB localRoomClip, int packedLight, int overlay, int color,
                                 String onlyBone, float extraHeadYawRad, float extraHeadPitchRad) {
        return render(null, null, 0.0F, 0.0F, geoPath, animPath, clipName, seconds, worldPose, modelSpace, buffer,
            localRoomClip, packedLight, overlay, color, onlyBone, extraHeadYawRad, extraHeadPitchRad);
    }

    /**
     * Renders a GeckoLib model with optional per-entity quintic `AnimationPlayback` cross-fading.
     * Whenever `ownerKey != null`, the entity's displayed pose & monotonic clock stay live across clips
     * (even when `blendTicks == 0`), so subsequent transitions blend smoothly instead of hard-snapping.
     */
    public static boolean render(@Nullable Object ownerKey, @Nullable String clipKey,
                                 float clockTicks, float blendTicks,
                                 String geoPath, String animPath, String clipName, float seconds,
                                 PoseStack worldPose, PoseStack modelSpace, VertexConsumer buffer,
                                 AABB localRoomClip, int packedLight, int overlay, int color,
                                 @Nullable String onlyBone, float extraHeadYawRad, float extraHeadPitchRad) {
        BakedGeoModel model = GeckoLibResources.getBakedModels().cache().get(MyriadCalamity.id("entity/" + geoPath));
        if (model == null) return false;

        TrackClip clip = clip(animPath, clipName);
        float sampleTime = 0;
        if (clip != null && clip.length > 0) {
            sampleTime = clip.loop ? (seconds % clip.length + clip.length) % clip.length : Math.min(Math.max(0, seconds), clip.length);
        }

        Map<String, AnimationPlayback.Pose> blended = null;
        if (ownerKey != null && clipKey != null) {
            Map<String, AnimationPlayback.Pose> sampled = new HashMap<>();
            for (GeoBone root : model.topLevelBones()) {
                if (onlyBone != null && !onlyBone.equals(root.name())) continue;
                collectSampledPoses(root, clip, sampleTime, sampled);
            }
            blended = PLAYBACKS.computeIfAbsent(ownerKey, ignored -> new AnimationPlayback())
                .apply(clipKey, clockTicks, Math.max(0.0F, blendTicks), sampled);
        }

        for (GeoBone root : model.topLevelBones()) {
            if (onlyBone != null && !onlyBone.equals(root.name())) continue;
            if (blended != null) {
                applyBlendedPose(root, blended, extraHeadYawRad, extraHeadPitchRad);
            } else {
                applyTrack(root, clip, sampleTime, extraHeadYawRad, extraHeadPitchRad);
            }
            renderBone(root, worldPose, modelSpace, buffer, localRoomClip, packedLight, overlay, color);
            resetBone(root);
        }
        return true;
    }

    private static void collectSampledPoses(GeoBone bone, @Nullable TrackClip clip, float seconds,
                                            Map<String, AnimationPlayback.Pose> out) {
        float[] pos = {0.0F, 0.0F, 0.0F};
        float[] rotDeg = {0.0F, 0.0F, 0.0F};
        float[] scl = {1.0F, 1.0F, 1.0F};
        if (clip != null) {
            BoneTracks tracks = clip.bones.get(bone.name());
            if (tracks != null) {
                double time = seconds;
                if (tracks.position.hasFrames()) {
                    pos[0] = tracks.position.x.sample(time, 0);
                    pos[1] = tracks.position.y.sample(time, 0);
                    pos[2] = tracks.position.z.sample(time, 0);
                }
                if (tracks.rotation.hasFrames()) {
                    // AnimationPlayback operates in degrees so full-turn wrapping stays exact.
                    rotDeg[0] = (float) Math.toDegrees(tracks.rotation.x.sample(time, 0));
                    rotDeg[1] = (float) Math.toDegrees(tracks.rotation.y.sample(time, 0));
                    rotDeg[2] = (float) Math.toDegrees(tracks.rotation.z.sample(time, 0));
                }
                if (tracks.scale.hasFrames()) {
                    scl[0] = tracks.scale.x.sample(time, 1);
                    scl[1] = tracks.scale.y.sample(time, 1);
                    scl[2] = tracks.scale.z.sample(time, 1);
                }
            }
        }
        out.put(bone.name(), new AnimationPlayback.Pose(pos, rotDeg, scl));
        for (GeoBone child : bone.children()) {
            collectSampledPoses(child, clip, seconds, out);
        }
    }

    private static void applyBlendedPose(GeoBone bone, Map<String, AnimationPlayback.Pose> blended,
                                         float extraHeadYawRad, float extraHeadPitchRad) {
        BoneSnapshot snapshot = BoneSnapshot.create(bone);
        AnimationPlayback.Pose pose = blended.get(bone.name());
        if (pose != null) {
            snapshot.setTranslation(pose.position()[0], pose.position()[1], pose.position()[2]);
            snapshot.setRotation(
                (float) Math.toRadians(pose.rotation()[0]),
                (float) Math.toRadians(pose.rotation()[1]),
                (float) Math.toRadians(pose.rotation()[2]));
            snapshot.setScale(pose.scale()[0], pose.scale()[1], pose.scale()[2]);
        }
        if ((extraHeadYawRad != 0.0F || extraHeadPitchRad != 0.0F) && "head".equals(bone.name())) {
            snapshot.setRotY(snapshot.getRotY() + extraHeadYawRad);
            snapshot.setRotX(snapshot.getRotX() + extraHeadPitchRad);
        }
        snapshot.apply();
        for (GeoBone child : bone.children()) {
            applyBlendedPose(child, blended, extraHeadYawRad, extraHeadPitchRad);
        }
    }

    private static TrackClip clip(String animPath, String clipName) {
        if (animPath == null || clipName == null) return null;
        Identifier loc = MyriadCalamity.id("entity/" + animPath);
        BakedAnimations baked = GeckoLibResources.getBakedAnimations().cache().get(loc);
        if (baked == null) return null;
        if (LAST_BAKED.get(loc) != baked) {
            LAST_BAKED.put(loc, baked);
            CLIP_CACHE.remove(loc);
        }
        Map<String, TrackClip> clips = CLIP_CACHE.computeIfAbsent(loc, ignored -> new HashMap<>());
        return clips.computeIfAbsent(clipName, name -> {
            Animation animation = baked.getAnimation(name);
            return animation == null ? null : new TrackClip(animation);
        });
    }

    static void applyTrack(GeoBone bone, TrackClip clip, float seconds,
                           float extraHeadYawRad, float extraHeadPitchRad) {
        BoneSnapshot snapshot = BoneSnapshot.create(bone);
        if (clip != null) {
            BoneTracks tracks = clip.bones.get(bone.name());
            if (tracks != null) {
                double time = seconds;
                if (tracks.position.hasFrames()) {
                    snapshot.setTranslation(tracks.position.x.sample(time, 0),
                        tracks.position.y.sample(time, 0), tracks.position.z.sample(time, 0));
                }
                if (tracks.rotation.hasFrames()) {
                    snapshot.setRotation(tracks.rotation.x.sample(time, 0),
                        tracks.rotation.y.sample(time, 0), tracks.rotation.z.sample(time, 0));
                }
                if (tracks.scale.hasFrames()) {
                    snapshot.setScale(tracks.scale.x.sample(time, 1),
                        tracks.scale.y.sample(time, 1), tracks.scale.z.sample(time, 1));
                }
            }
        }
        if ((extraHeadYawRad != 0.0F || extraHeadPitchRad != 0.0F) && "head".equals(bone.name())) {
            snapshot.setRotY(snapshot.getRotY() + extraHeadYawRad);
            snapshot.setRotX(snapshot.getRotX() + extraHeadPitchRad);
        }
        snapshot.apply();
        for (GeoBone child : bone.children()) applyTrack(child, clip, seconds, extraHeadYawRad, extraHeadPitchRad);
    }

    static void resetBone(GeoBone bone) {
        bone.frameSnapshot = null;
        for (GeoBone child : bone.children()) resetBone(child);
    }

    private static void renderBone(GeoBone bone, PoseStack worldPose, PoseStack localPose,
                                   VertexConsumer buffer, AABB roomClip, int packedLight, int overlay, int color) {
        if (bone.frameSnapshot != null && bone.frameSnapshot.isHidden()) return;
        localPose.pushPose();
        RenderUtil.prepMatrixForBone(localPose, bone);

        if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
            if (bone instanceof CuboidGeoBone cuboid) {
                for (GeoCube cube : cuboid.cubes) {
                    localPose.pushPose();
                    cube.translateToPivotPoint(localPose);
                    cube.rotate(localPose);
                    cube.translateAwayFromPivotPoint(localPose);
                    emitCube(cube, worldPose.last(), localPose.last(), buffer, roomClip, packedLight, overlay, color);
                    localPose.popPose();
                }
            }
            for (GeoBone child : bone.children()) {
                renderBone(child, worldPose, localPose, buffer, roomClip, packedLight, overlay, color);
            }
        }
        localPose.popPose();
    }

    private static void emitCube(GeoCube cube, PoseStack.Pose cameraPose, PoseStack.Pose localPose,
                                 VertexConsumer buffer, AABB roomClip, int packedLight, int overlay, int color) {
        Matrix4f localMat = localPose.pose();
        Matrix3f localNorm = localPose.normal();
        Vector4f tmp = new Vector4f();
        Vector3f norm = new Vector3f();

        for (GeoQuad quad : cube.quads()) {
            if (quad == null) continue;
            norm.set(quad.normalX(), quad.normalY(), quad.normalZ()).mul(localNorm);
            if (norm.lengthSquared() > 1.0E-8F) norm.normalize();

            GeoVertex[] verts = quad.vertices();
            if (roomClip == null) {
                for (GeoVertex v : verts) {
                    tmp.set(v.posX(), v.posY(), v.posZ(), 1F).mul(localMat);
                    buffer.addVertex(cameraPose, tmp.x, tmp.y, tmp.z)
                        .setColor(color).setUv(v.texU(), v.texV())
                        .setOverlay(overlay).setLight(packedLight)
                        .setNormal(cameraPose, norm.x, norm.y, norm.z);
                }
            } else {
                var poly = List.of(
                    toVertex(verts[0], localMat, tmp),
                    toVertex(verts[1], localMat, tmp),
                    toVertex(verts[2], localMat, tmp),
                    toVertex(verts[3], localMat, tmp)
                );
                List<ZombossRoomClip.Vertex> clipped = ZombossRoomClip.texturedPolygon(poly, roomClip);
                if (clipped.size() == 4) {
                    for (ZombossRoomClip.Vertex v : clipped) emitVertex(cameraPose, buffer, v, norm, packedLight, overlay, color);
                } else if (clipped.size() >= 3) {
                    for (int i = 2; i < clipped.size(); i++) {
                        emitVertex(cameraPose, buffer, clipped.getFirst(), norm, packedLight, overlay, color);
                        emitVertex(cameraPose, buffer, clipped.get(i - 1), norm, packedLight, overlay, color);
                        emitVertex(cameraPose, buffer, clipped.get(i), norm, packedLight, overlay, color);
                        emitVertex(cameraPose, buffer, clipped.get(i), norm, packedLight, overlay, color);
                    }
                }
            }
        }
    }

    private static ZombossRoomClip.Vertex toVertex(GeoVertex v, Matrix4f localMat, Vector4f tmp) {
        tmp.set(v.posX(), v.posY(), v.posZ(), 1F).mul(localMat);
        return new ZombossRoomClip.Vertex(new Vec3(tmp.x, tmp.y, tmp.z), v.texU(), v.texV());
    }

    private static void emitVertex(PoseStack.Pose cameraPose, VertexConsumer buffer,
                                   ZombossRoomClip.Vertex v, Vector3f norm, int packedLight, int overlay, int color) {
        buffer.addVertex(cameraPose, (float) v.pos().x, (float) v.pos().y, (float) v.pos().z)
            .setColor(color).setUv(v.u(), v.v())
            .setOverlay(overlay).setLight(packedLight)
            .setNormal(cameraPose, norm.x, norm.y, norm.z);
    }

    static final class TrackClip {
        final float length;
        final boolean loop;
        final Map<String, BoneTracks> bones = new HashMap<>();

        TrackClip(Animation animation) {
            length = (float) animation.length();
            loop = animation.loopType() == LoopType.LOOP;
            for (BoneAnimation bone : animation.boneAnimations()) {
                bones.put(bone.boneName(), new BoneTracks(
                    new VectorTrack(bone.positionKeyFrames()),
                    new VectorTrack(bone.rotationKeyFrames()),
                    new VectorTrack(bone.scaleKeyFrames())));
            }
        }
    }

    private record BoneTracks(VectorTrack position, VectorTrack rotation, VectorTrack scale) {}

    private record VectorTrack(AxisTrack x, AxisTrack y, AxisTrack z) {
        VectorTrack(KeyframeStack frames) {
            this(new AxisTrack(frames.xKeyframes()), new AxisTrack(frames.yKeyframes()), new AxisTrack(frames.zKeyframes()));
        }

        boolean hasFrames() { return x.frames.length > 0 || y.frames.length > 0 || z.frames.length > 0; }
    }

    private static final class AxisTrack {
        final Keyframe[] frames;
        final double[] times;

        AxisTrack(Keyframe[] frames) {
            this.frames = frames;
            this.times = new double[frames.length];
            for (int i = 0; i < frames.length; i++) {
                times[i] = frames[i].startTime();
            }
        }

        float sample(double time, float fallback) {
            if (frames.length == 0) return fallback;
            if (time <= times[0]) return (float) frames[0].endValue().get(null);
            int last = times.length - 1;
            if (time >= times[last]) return (float) frames[last].endValue().get(null);
            int index = Arrays.binarySearch(times, time);
            if (index >= 0) return (float) frames[index].endValue().get(null);
            index = -index - 1;
            var frame = frames[index];
            double start = frame.startValue().get(null);
            double end = frame.endValue().get(null);
            double elapsed = time - times[index - 1];
            double progress = frame.length() == 0 ? 0 : elapsed / frame.length();
            return (float) new EasingState(frame.easingType(), frame.easingArgs(), progress, start, end).interpolate(null);
        }
    }
}
