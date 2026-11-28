package net.xuwu.myriadcalamity.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;

/** Verifies the shipped GeckoLib files still reproduce the original combat-timed poses. */
public final class BossGeoAnimationTest {
    public static void main(String[] args) throws Exception {
        int checks = 0;
        for (String boss : List.of("cogwork_dancer", "yang_jian", "divine_dragon")) {
            Path source = Path.of("src/main/resources/assets/myriad_calamity/boss_animations", boss + ".json");
            JsonObject expected;
            try (var reader = Files.newBufferedReader(source)) {
                expected = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("clips");
            }

            String path = "geckolib/animations/entity/" + boss + ".animation.json";
            JsonObject packed;
            try (var stream = BossGeoAnimationTest.class.getResourceAsStream("/assets/myriad_calamity/" + path);
                 var reader = new java.io.InputStreamReader(java.util.Objects.requireNonNull(stream, path),
                     java.nio.charset.StandardCharsets.UTF_8)) {
                packed = JsonParser.parseReader(reader).getAsJsonObject();
            }
            BakedAnimations baked = new GeckoLibGsonLoader().bakeGeckoLibAnimationsFile(Identifier.fromNamespaceAndPath("myriad_calamity", path), packed,
                MathParser.createWithDeduplication());
            if (!baked.animations().keySet().equals(expected.keySet()))
                throw new AssertionError(boss + ": GeckoLib dropped a clip");

            for (var entry : expected.entrySet()) {
                JsonObject authored = entry.getValue().getAsJsonObject();
                var clip = new BossGeoAnimations.Clip(baked.getAnimation(entry.getKey()));
                float length = authored.get("length").getAsFloat();
                if (Math.abs(clip.length() - length) > 1e-6F || clip.loop() != authored.get("loop").getAsBoolean())
                    throw new AssertionError(boss + ": duration or loop changed for " + entry.getKey());
                checks++;

                for (var bone : authored.getAsJsonObject("bones").entrySet()) {
                    JsonObject channels = bone.getValue().getAsJsonObject();
                    float[][] positions = readKeys(channels.getAsJsonArray("position"));
                    float[][] rotations = readKeys(channels.getAsJsonArray("rotation"));
                    float[][] scales = readKeys(channels.getAsJsonArray("scale"));
                    for (float time : new float[]{0, length * .271F, length * .639F, length, length + 1}) {
                        var pose = clip.sample(bone.getKey(), time);
                        String name = boss + "/" + entry.getKey() + "/" + bone.getKey();
                        compare(AnimationTrack.sample(positions, time, 0), pose.position(), name + " position");
                        compare(AnimationTrack.sample(rotations, time, 0), pose.rotation(), name + " rotation");
                        compare(AnimationTrack.sample(scales, time, 1), pose.scale(), name + " scale");
                        checks += 9;
                    }
                }
            }
        }

        var expected = new PoseStack();
        expected.translate(5 / 16f, -12 / 16f, 7 / 16f);
        expected.mulPose(new Quaternionf().rotationZYX((float)Math.toRadians(32),
            (float)Math.toRadians(30), (float)Math.toRadians(-7)));
        expected.scale(1.1F, 1.2F, 0.9F);
        var actual = new PoseStack();
        new BossGeoMesh("sample", new JsonArray()).transform(actual, new float[]{4, -10, 4},
            new float[]{6, 15, 12}, new float[]{1, -2, 3}, new float[]{-13, 15, 20}, new float[]{1.1F, 1.2F, .9F});
        if (!expected.last().pose().equals(actual.last().pose(), 1e-6F))
            throw new AssertionError("GeckoLib bone changed the model/attachment coordinate frame");
        System.out.println("GeckoLib asset/pose checks passed: " + (checks + 1));
    }

    private static float[][] readKeys(JsonArray array) {
        if (array == null) return null;
        float[][] keys = new float[array.size()][4];
        for (int i = 0; i < keys.length; i++) {
            JsonArray key = array.get(i).getAsJsonArray();
            for (int j = 0; j < 4; j++) keys[i][j] = key.get(j).getAsFloat();
        }
        return keys;
    }

    private static void compare(float[] expected, float[] actual, String name) {
        for (int i = 0; i < expected.length; i++) {
            if (!(Math.abs(expected[i] - actual[i]) < .002F))
                throw new AssertionError(name + ": expected " + expected[i] + " but was " + actual[i]);
        }
    }
}
