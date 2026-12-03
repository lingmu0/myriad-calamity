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
import net.minecraft.client.model.EntityModel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.DivineDragon;
import net.xuwu.myriadcalamity.entity.DivineDragonMath;

/** Articulated 87-bone Blockbench mesh (V5-Opt + inverted-hull glow shells) and genuine Sekiro c5200 animator. */
public final class DivineDragonModel extends EntityModel<DivineDragon> {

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

    @Override
    public void setupAnim(DivineDragon boss, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float partial = Mth.clamp(age - boss.tickCount, 0.0F, 1.0F);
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

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        float finalAlpha = Mth.clamp(alpha * renderAlpha, 0.0F, 1.0F);
        if (finalAlpha <= 0.015F) return;
        int color = FastColor.ARGB32.color(
            (int) (finalAlpha * 255.0F),
            (int) (Mth.clamp(red, 0.0F, 1.0F) * 255.0F),
            (int) (Mth.clamp(green, 0.0F, 1.0F) * 255.0F),
            (int) (Mth.clamp(blue, 0.0F, 1.0F) * 255.0F));
        pose.pushPose();
        pose.translate(0.0, 1.5, 0.0);
        for (Bone root : roots) renderBone(root, pose, buffer, light, overlay, color, false);
        pose.popPose();
    }

    /** Renders the 28 backface-culled inverted-hull emissive aura shells around the Seven-Branched Sword & eyes. */
    public void renderGlowShells(PoseStack pose, VertexConsumer buffer, int overlay, float alpha) {
        // Keep the aura sleek and subtle at 2.25x scale so fast sword sweeps never read as double-image ghosting.
        float shellAlpha = Mth.clamp(alpha * renderAlpha * glowIntensity * 0.24F * shellPulse, 0.0F, 1.0F);
        if (shellAlpha <= 0.02F) return;
        int color = FastColor.ARGB32.color((int) (shellAlpha * 255.0F), 255, 255, 255);
        pose.pushPose();
        pose.translate(0.0, 1.5, 0.0);
        for (Bone root : roots) renderBone(root, pose, buffer, 15728880, overlay, color, true);
        pose.popPose();
    }

    private void renderBone(Bone b, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, boolean shellsOnly) {
        pose.pushPose();
        b.mesh.transform(pose, b.pivot, b.baseRotation, b.position, b.rotation, b.scale);
        b.mesh.draw(pose, buffer, light, overlay, color, shellsOnly, glowIntensity > 0.2F);
        for (Bone child : b.children) renderBone(child, pose, buffer, light, overlay, color, shellsOnly);
        pose.popPose();
    }
}
