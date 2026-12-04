package net.xuwu.myriadcalamity.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.DivineDragon;
import net.xuwu.myriadcalamity.entity.DivineDragonMath;

/** Articulated 87-bone Blockbench mesh (V5-Opt + inverted-hull glow shells) and genuine Sekiro c5200 animator. */
public final class DivineDragonModel {

    private static final class Bone {
        String name;
        float[] pivot, baseRotation;
        float[] position = {0, 0, 0}, rotation = {0, 0, 0}, scale = {1, 1, 1};
        BossGeoMesh mesh;
        final List<Bone> children = new ArrayList<>();
    }


    private final List<Bone> roots = new ArrayList<>();
    private final Map<String, Bone> bones = new HashMap<>();
    private final BossGeoAnimations clips = new BossGeoAnimations("divine_dragon");
    private final Map<DivineDragon, AnimationPlayback> playback = new WeakHashMap<>();

    private float renderAlpha = 1.0F;
    private float glowIntensity = 1.0F;
    private float shellPulse = 1.0F;

    public DivineDragonModel(ResourceManager resources) {
        JsonObject mesh = read(resources, "mesh/divine_dragon.json");
        for (JsonElement root : mesh.getAsJsonArray("bones")) {
            roots.add(parseBone(root.getAsJsonObject()));
        }
    }

    private static JsonObject read(ResourceManager resources, String path) {
        try (var stream = resources.getResourceOrThrow(MyriadCalamity.id(path)).open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load Divine Dragon asset " + path, ex);
        }
    }

    private static float[] array(JsonArray data) {
        float[] result = new float[data.size()];
        for (int i = 0; i < result.length; i++) result[i] = data.get(i).getAsFloat();
        return result;
    }

    private Bone parseBone(JsonObject data) {
        Bone b = new Bone();
        b.name = data.get("name").getAsString();
        b.pivot = array(data.getAsJsonArray("pivot"));
        b.baseRotation = array(data.getAsJsonArray("rotation"));
        b.mesh = new BossGeoMesh(b.name, data.getAsJsonArray("faces"));
        for (JsonElement child : data.getAsJsonArray("children")) {
            b.children.add(parseBone(child.getAsJsonObject()));
        }
        bones.put(b.name, b);
        return b;
    }

    void setupAnim(DivineDragon boss, float partial) {
        float age = boss.tickCount + partial;
        int action = boss.action();
        String clipName;
        float time;

        shellPulse = 0.78F + 0.22F * Mth.sin(age * 0.14F);
        if (boss.isDissolving()) {
            clipName = "death_dissolve";
            float dissolveAge = boss.dissolveAge(partial);
            time = DivineDragon.animationTimeSeconds(action, boss.grabState(), 0.0F, age, true, dissolveAge);
            renderAlpha = DivineDragonMath.dissolveAlpha(dissolveAge);
            glowIntensity = Math.max(0.0F, 1.0F - dissolveAge / 64.0F);
        } else {
            renderAlpha = 1.0F;
            glowIntensity = 1.0F;
            clipName = DivineDragon.clipNameForAction(action);
            float actAge = Math.max(0.0F, boss.actionAge(partial));
            time = DivineDragon.animationTimeSeconds(action, boss.grabState(), actAge, age, false, 0.0F);
        }

        BossGeoAnimations.Clip clip = clips.get(clipName);
        if (clip == null) clip = clips.get("idle");
        if (clip == null) return;
        time = clip.loop() ? time % clip.length() : Math.min(time, clip.length());

        Map<String, AnimationPlayback.Pose> sampled = new HashMap<>(bones.size());
        for (Bone b : bones.values()) {
            sampled.put(b.name, clip.sample(b.name, time));
        }

        float blend = switch (boss.isDissolving() ? DivineDragon.DEATH_DISSOLVE : action) {
            case DivineDragon.IDLE -> 16.0F;
            case DivineDragon.STAGGER_COLLAPSE -> 8.0F;
            case DivineDragon.DEATH_DISSOLVE -> 10.0F;
            default -> DivineDragon.ATTACK_BLEND_TICKS;
        };
        String clipKey = (action == DivineDragon.IDLE && !boss.isDissolving())
            ? "0:idle"
            : (action + ":" + clipName + ":" + boss.actionStartTick());
        Map<String, AnimationPlayback.Pose> blended = playback
            .computeIfAbsent(boss, ignored -> new AnimationPlayback())
            .apply(clipKey, age, blend, sampled);

        for (Bone b : bones.values()) {
            AnimationPlayback.Pose p = blended.get(b.name);
            if (p != null) {
                b.position = p.position();
                b.rotation = p.rotation();
                b.scale = p.scale();
            }
        }
    }

    private record Frame(Map<String, AnimationPlayback.Pose> joints, float alpha, float glow, float pulse) {}

    record Geometry(RiggedBossRenderer.Mesh body, RiggedBossRenderer.Mesh shell) {}

    Geometry snapshot() {
        Map<String, AnimationPlayback.Pose> joints = new HashMap<>(bones.size());
        for (Bone bone : bones.values()) {
            joints.put(bone.name, new AnimationPlayback.Pose(bone.position, bone.rotation, bone.scale));
        }
        Frame frame = new Frame(joints, renderAlpha, glowIntensity, shellPulse);
        return new Geometry(
            (pose, vertices, light, overlay, tint) -> draw(frame, pose, vertices, light, overlay, tint, false),
            (pose, vertices, light, overlay, tint) -> draw(frame, pose, vertices, light, overlay, tint, true));
    }

    private void draw(Frame frame, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color,
                      boolean shellsOnly) {
        float alpha = (color >>> 24) * frame.alpha();
        if (shellsOnly) alpha *= frame.glow() * .24F * frame.pulse();
        int opacity = Math.round(alpha);
        if (opacity <= (shellsOnly ? 5 : 3)) return;
        int tint = (color & 0x00FFFFFF) | opacity << 24;
        pose.pushPose();
        pose.translate(0.0, 1.5, 0.0);
        for (Bone root : roots) renderBone(root, frame, pose, buffer, light, overlay, tint, shellsOnly);
        pose.popPose();
    }

    private void renderBone(Bone b, Frame frame, PoseStack pose,
                            VertexConsumer buffer, int light, int overlay, int color, boolean shellsOnly) {
        AnimationPlayback.Pose joint = frame.joints().get(b.name);
        pose.pushPose();
        b.mesh.transform(pose, b.pivot, b.baseRotation, joint.position(), joint.rotation(), joint.scale());
        b.mesh.draw(pose, buffer, light, overlay, color, shellsOnly, frame.glow() > 0.2F);
        for (Bone child : b.children) renderBone(child, frame, pose, buffer, light, overlay, color, shellsOnly);
        pose.popPose();
    }
}
