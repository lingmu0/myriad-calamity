package net.xuwu.myriadcalamity.client;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.xuwu.myriadcalamity.MyriadCalamity;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.EasingState;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;

/** Samples GeckoLib clips at the authoritative combat time, including skips and windup stretching. */
final class BossGeoAnimations {
    private final String resource;
    private BakedAnimations baked;
    private final Map<String, Clip> clips = new HashMap<>();

    BossGeoAnimations(String resource) {
        this.resource = resource;
    }

    Clip get(String name) {
        BakedAnimations current = GeckoLibResources.getBakedAnimations().cache().get(MyriadCalamity.id("entity/" + resource));
        if (current != baked) {
            clips.clear();
            baked = current;
        }
        return baked == null ? null : clips.computeIfAbsent(name, key -> {
            Animation animation = baked.getAnimation(key);
            return animation == null ? null : new Clip(animation);
        });
    }

    static final class Clip {
        private final float length;
        private final boolean loop;
        private final Map<String, BoneTracks> bones = new HashMap<>();

        Clip(Animation animation) {
            length = (float)(animation.length() / 1.0);
            loop = animation.loopType() == LoopType.LOOP;
            for (BoneAnimation bone : animation.boneAnimations()) {
                bones.put(bone.boneName(), new BoneTracks(new VectorTrack(bone.positionKeyFrames()),
                    new VectorTrack(bone.rotationKeyFrames()), new VectorTrack(bone.scaleKeyFrames())));
            }
        }

        float length() { return length; }
        boolean loop() { return loop; }

        AnimationPlayback.Pose sample(String bone, float seconds) {
            BoneTracks tracks = bones.get(bone);
            if (tracks == null)
                return new AnimationPlayback.Pose(new float[3], new float[3], new float[]{1, 1, 1});

            double time = seconds * 1.0;
            float[] position = tracks.position.sample(time, 0);
            position[0] = -position[0];
            float[] rotation = tracks.rotation.sample(time, 0);
            for (int i = 0; i < 3; i++) rotation[i] = (float)Math.toDegrees(rotation[i]);
            return new AnimationPlayback.Pose(position, rotation, tracks.scale.sample(time, 1));
        }
    }

    private record BoneTracks(VectorTrack position, VectorTrack rotation, VectorTrack scale) {}

    private record VectorTrack(AxisTrack x, AxisTrack y, AxisTrack z) {
        VectorTrack(KeyframeStack frames) {
            this(new AxisTrack(frames.xKeyframes()), new AxisTrack(frames.yKeyframes()), new AxisTrack(frames.zKeyframes()));
        }

        float[] sample(double time, float fallback) {
            return new float[]{x.sample(time, fallback), y.sample(time, fallback), z.sample(time, fallback)};
        }
    }

    private static final class AxisTrack {
        private final Keyframe[] frames;
        private final double[] times;

        AxisTrack(Keyframe[] frames) {
            this.frames = frames;
            this.times = new double[frames.length];
            double time = 0;
            for (int i = 0; i < frames.length; i++) {
                time = frames[i].startTime();
                times[i] = time;
            }
        }

        float sample(double time, float fallback) {
            if (frames.length == 0) return fallback;
            if (time <= times[0]) return (float)frames[0].endValue().get(null);
            int last = times.length - 1;
            if (time >= times[last]) return (float)frames[last].endValue().get(null);
            int index = Arrays.binarySearch(times, time);
            if (index >= 0) return (float)frames[index].endValue().get(null);
            index = -index - 1;
            var frame = frames[index];
            double start = frame.startValue().get(null);
            double end = frame.endValue().get(null);
            double elapsed = time - times[index - 1];
            return (float)new EasingState(frame.easingType(), frame.easingArgs(), elapsed / frame.length(), start, end).interpolate(null);
        }
    }
}
