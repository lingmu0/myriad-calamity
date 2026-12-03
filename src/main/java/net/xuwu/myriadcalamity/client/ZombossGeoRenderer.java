package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Renders native Blockbench GeckoLib (.geo.json + .animation.json) models via GeckoLibCache,
 * with exact per-quad UV-interpolating arena boundary clipping when rendering Zomboss parts.
 */
public final class ZombossGeoRenderer {
    private static final Map<ResourceLocation, BakedAnimations> LAST_BAKED = new HashMap<>();
    private static final Map<ResourceLocation, Map<String, TrackClip>> CLIP_CACHE = new HashMap<>();

    private ZombossGeoRenderer() {}

    public static boolean render(String geoPath, String animPath, String clipName, float seconds,
                                 PoseStack worldPose, PoseStack modelSpace, VertexConsumer buffer,
                                 AABB localRoomClip, int overlay, int color) {
        return render(geoPath, animPath, clipName, seconds, worldPose, modelSpace, buffer,
            localRoomClip, LightTexture.FULL_BRIGHT, overlay, color, null, 0.0F, 0.0F);
    }

    public static boolean render(String geoPath, String animPath, String clipName, float seconds,
                                 PoseStack worldPose, PoseStack modelSpace, VertexConsumer buffer,
                                 AABB localRoomClip, int packedLight, int overlay, int color,
                                 String onlyBone, float extraHeadYawRad, float extraHeadPitchRad) {
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(MyriadCalamity.id("geo/entity/" + geoPath + ".geo.json"));
        if (model == null) return false;

        TrackClip clip = clip(animPath, clipName);
        float sampleTime = 0;
        if (clip != null && clip.length > 0) {
            sampleTime = clip.loop ? (seconds % clip.length + clip.length) % clip.length : Math.min(Math.max(0, seconds), clip.length);
        }

        for (GeoBone root : model.topLevelBones()) {
            if (onlyBone != null && !onlyBone.equals(root.getName())) continue;
            applyTrack(root, clip, sampleTime, extraHeadYawRad, extraHeadPitchRad);
            renderBone(root, worldPose, modelSpace, buffer, localRoomClip, packedLight, overlay, color);
            resetBone(root);
        }
        return true;
    }

    private static TrackClip clip(String animPath, String clipName) {
        if (animPath == null || clipName == null) return null;
        ResourceLocation loc = MyriadCalamity.id("animations/entity/" + animPath + ".animation.json");
        BakedAnimations baked = GeckoLibCache.getBakedAnimations().get(loc);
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

    private static BoneSnapshot initialSnapshot(GeoBone bone) {
        BoneSnapshot init = bone.getInitialSnapshot();
        if (init == null) {
            bone.saveInitialSnapshot();
            init = bone.getInitialSnapshot();
        }
        return init;
    }

    static void applyTrack(GeoBone bone, TrackClip clip, float seconds,
                           float extraHeadYawRad, float extraHeadPitchRad) {
        BoneSnapshot init = initialSnapshot(bone);
        bone.setPosX(init.getOffsetX());
        bone.setPosY(init.getOffsetY());
        bone.setPosZ(init.getOffsetZ());
        bone.setRotX(init.getRotX());
        bone.setRotY(init.getRotY());
        bone.setRotZ(init.getRotZ());
        bone.setScaleX(init.getScaleX());
        bone.setScaleY(init.getScaleY());
        bone.setScaleZ(init.getScaleZ());

        if (clip != null) {
            BoneTracks tracks = clip.bones.get(bone.getName());
            if (tracks != null) {
                double ticks = seconds * 20.0;
                if (tracks.position.hasFrames()) {
                    bone.setPosX(init.getOffsetX() + tracks.position.x.sample(ticks, 0));
                    bone.setPosY(init.getOffsetY() + tracks.position.y.sample(ticks, 0));
                    bone.setPosZ(init.getOffsetZ() + tracks.position.z.sample(ticks, 0));
                }
                if (tracks.rotation.hasFrames()) {
                    bone.setRotX(init.getRotX() + tracks.rotation.x.sample(ticks, 0));
                    bone.setRotY(init.getRotY() + tracks.rotation.y.sample(ticks, 0));
                    bone.setRotZ(init.getRotZ() + tracks.rotation.z.sample(ticks, 0));
                }
                if (tracks.scale.hasFrames()) {
                    bone.setScaleX(tracks.scale.x.sample(ticks, 1));
                    bone.setScaleY(tracks.scale.y.sample(ticks, 1));
                    bone.setScaleZ(tracks.scale.z.sample(ticks, 1));
                }
            }
        }
        if ((extraHeadYawRad != 0.0F || extraHeadPitchRad != 0.0F) && "head".equals(bone.getName())) {
            bone.setRotY(bone.getRotY() + extraHeadYawRad);
            bone.setRotX(bone.getRotX() + extraHeadPitchRad);
        }
        for (GeoBone child : bone.getChildBones()) applyTrack(child, clip, seconds, extraHeadYawRad, extraHeadPitchRad);
    }

    static void resetBone(GeoBone bone) {
        BoneSnapshot init = initialSnapshot(bone);
        bone.setPosX(init.getOffsetX());
        bone.setPosY(init.getOffsetY());
        bone.setPosZ(init.getOffsetZ());
        bone.setRotX(init.getRotX());
        bone.setRotY(init.getRotY());
        bone.setRotZ(init.getRotZ());
        bone.setScaleX(init.getScaleX());
        bone.setScaleY(init.getScaleY());
        bone.setScaleZ(init.getScaleZ());
        for (GeoBone child : bone.getChildBones()) resetBone(child);
    }

    private static void renderBone(GeoBone bone, PoseStack worldPose, PoseStack localPose,
                                   VertexConsumer buffer, AABB roomClip, int packedLight, int overlay, int color) {
        if (bone.isHidden()) return;
        localPose.pushPose();
        RenderUtil.prepMatrixForBone(localPose, bone);

        if (!bone.isHidingChildren()) {
            for (GeoCube cube : bone.getCubes()) {
                localPose.pushPose();
                RenderUtil.translateToPivotPoint(localPose, cube);
                RenderUtil.rotateMatrixAroundCube(localPose, cube);
                RenderUtil.translateAwayFromPivotPoint(localPose, cube);
                emitCube(cube, worldPose.last(), localPose.last(), buffer, roomClip, packedLight, overlay, color);
                localPose.popPose();
            }
            for (GeoBone child : bone.getChildBones()) {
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
            norm.set(quad.normal()).mul(localNorm);
            if (norm.lengthSquared() > 1.0E-8F) norm.normalize();

            GeoVertex[] verts = quad.vertices();
            if (roomClip == null) {
                for (GeoVertex v : verts) {
                    Vector3f p = v.position();
                    tmp.set(p.x, p.y, p.z, 1F).mul(localMat);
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
        Vector3f p = v.position();
        tmp.set(p.x, p.y, p.z, 1F).mul(localMat);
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
            length = (float) (animation.length() / 20.0);
            loop = animation.loopType() == Animation.LoopType.LOOP;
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
        VectorTrack(KeyframeStack<Keyframe<MathValue>> frames) {
            this(new AxisTrack(frames.xKeyframes().toArray(Keyframe<?>[]::new)),
                new AxisTrack(frames.yKeyframes().toArray(Keyframe<?>[]::new)),
                new AxisTrack(frames.zKeyframes().toArray(Keyframe<?>[]::new)));
        }

        boolean hasFrames() { return x.frames.length > 0 || y.frames.length > 0 || z.frames.length > 0; }
    }

    private static final class AxisTrack {
        final Keyframe<?>[] frames;
        final double[] times;

        AxisTrack(Keyframe<?>[] frames) {
            this.frames = frames;
            this.times = new double[frames.length];
            double time = 0;
            for (int i = 0; i < frames.length; i++) {
                time += frames[i].length();
                times[i] = time;
            }
        }

        float sample(double time, float fallback) {
            if (frames.length == 0) return fallback;
            if (time <= times[0]) return (float) frames[0].endValue().get();
            int last = times.length - 1;
            if (time >= times[last]) return (float) frames[last].endValue().get();
            int index = Arrays.binarySearch(times, time);
            if (index >= 0) return (float) frames[index].endValue().get();
            index = -index - 1;
            var frame = frames[index];
            double start = frame.startValue().get();
            double end = frame.endValue().get();
            double elapsed = time - times[index - 1];
            return (float) frame.easingType().apply(new AnimationPoint(frame, elapsed, frame.length(), start, end));
        }
    }
}
