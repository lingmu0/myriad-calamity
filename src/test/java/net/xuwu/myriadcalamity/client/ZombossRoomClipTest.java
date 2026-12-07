package net.xuwu.myriadcalamity.client;

import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.ZombossCombat;
import net.xuwu.myriadcalamity.world.ZombossArena;
import org.joml.Vector3f;

public final class ZombossRoomClipTest {
    private static int checks;

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }

    private static void verifyTexturedClip() {
        AABB box = new AABB(0, 0, 0, 10, 10, 10);
        var quad = List.of(
            new ZombossRoomClip.Vertex(new Vec3(-10, 5, 2), 0.0F, 0.0F),
            new ZombossRoomClip.Vertex(new Vec3(10, 5, 2), 1.0F, 0.0F),
            new ZombossRoomClip.Vertex(new Vec3(10, 5, 8), 1.0F, 1.0F),
            new ZombossRoomClip.Vertex(new Vec3(-10, 5, 8), 0.0F, 1.0F)
        );
        var clipped = ZombossRoomClip.texturedPolygon(quad, box);
        check(clipped.size() == 4, "Half-clipped textured quad keeps 4 vertices");
        for (var v : clipped) {
            float expectedU = (float) ((v.pos().x + 10.0) / 20.0);
            check(Math.abs(v.u() - expectedU) < 1.0E-5F, "UV U coordinate interpolates linearly at room boundary");
        }
    }

    private static void verifyHeadOrientation() {
        for (float yaw : new float[] {0, 45, 90, 180, -60}) {
            for (float pitch : new float[] {-30, 0, 25}) {
                PoseStack pose = new PoseStack();
                ZombossRoomClip.orientHead(pose, yaw, pitch);
                Vector3f modelFront = new Vector3f(0, 0, -1).mul(pose.last().normal()).normalize();
                Vec3 expected = ZombossCombat.Facing.angles(yaw, pitch).forward();
                double dot = modelFront.x * expected.x + modelFront.y * expected.y + modelFront.z * expected.z;
                check(dot > 0.9999, "Head orientHead aligns Blockbench -Z front with Facing.forward for yaw=" + yaw + " pitch=" + pitch + " (dot=" + dot + ")");
            }
        }
    }

    private static void verifyRvEntranceClip() {
        var side = List.of(
            new ZombossRoomClip.Vertex(new Vec3(1, 0, -2), 0.0F, 0.0F),
            new ZombossRoomClip.Vertex(new Vec3(1, 0, 2), 1.0F, 0.0F),
            new ZombossRoomClip.Vertex(new Vec3(1, 2, 2), 1.0F, 1.0F),
            new ZombossRoomClip.Vertex(new Vec3(1, 2, -2), 0.0F, 1.0F)
        );
        Vec3 spawn = new Vec3(0, ZombossArena.FLOOR + 8.5, ZombossArena.MIN_Z - 5.5);
        check(ZombossRoomClip.texturedPolygon(side, ZombossArena.ROOM.move(spawn.scale(-1))).isEmpty(),
            "The RV is invisible while wholly outside the north wall");
        Vec3 position = spawn.add(0, 0, 4.5);
        var visible = ZombossRoomClip.texturedPolygon(side, ZombossArena.ROOM.move(position.scale(-1)));
        check(visible.size() == 4, "Only the portion across the wall is visible as the RV enters");
        int clippedVertices = 0;
        for (var vertex : visible) {
            double worldZ = vertex.pos().z + position.z;
            check(worldZ >= ZombossArena.MIN_Z, "The exterior portion stays hidden");
            if (worldZ == ZombossArena.MIN_Z) {
                clippedVertices++;
                check(vertex.u() == .75F && vertex.v() == vertex.pos().y / 2, "Wall vertices retain interpolated UVs");
            }
        }
        check(clippedVertices == 2, "Both crossing edges are clipped precisely at the world-space north wall");
    }

    private record HeadStart(Vec3 position, float yaw, float pitch) {}

    private record HeadPose(Vec3 position, float pitch) {
        static HeadPose atTick(HeadStart start, Vec3 target, int tick, java.lang.reflect.Method headY) throws Exception {
            double drop = Math.min(1.0, tick / (double) ZombossCombat.DEATH_DROP_TICKS);
            double progress = drop * drop * (3 - 2 * drop);
            Vec3 horizontal = start.position().lerp(target, progress);
            double y = (double) headY.invoke(null, tick, start.position().y);
            return new HeadPose(new Vec3(horizontal.x, y, horizontal.z), Mth.lerp((float) progress, start.pitch(), 16F));
        }
    }

    private static void verifyHeadDeath(BakedGeoModel model, Animation animation) throws Exception {
        var clip = new ZombossGeoRenderer.TrackClip(animation);
        // Exercise the production quad emitter without a running client or GeckoLib's global resource reload.
        var renderBone = ZombossGeoRenderer.class.getDeclaredMethod("renderBone", GeoBone.class,
            PoseStack.class, PoseStack.class, VertexConsumer.class, AABB.class, int.class, int.class, int.class);
        renderBone.setAccessible(true);
        var headY = ZombossCombat.class.getDeclaredMethod("deathHeadY", int.class, double.class);
        headY.setAccessible(true);
        var headBounds = ZombossCombat.Facing.class.getDeclaredMethod("bounds", Vec3.class);
        headBounds.setAccessible(true);

        var vertices = new ArrayList<Vec3>();
        var buffer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
            new Class<?>[] {VertexConsumer.class}, (proxy, method, args) -> {
                if (method.getName().equals("addVertex") && args.length == 4) {
                    vertices.add(new Vec3((float) args[1], (float) args[2], (float) args[3]));
                }
                return proxy;
            });
        for (HeadStart start : List.of(
                new HeadStart(new Vec3(.5, ZombossArena.FLOOR + 6.5, -2), 0F, 24F),
                new HeadStart(new Vec3(17.0, ZombossArena.FLOOR + 5.32, -13), 45F, -30F))) {
            Vec3 target = ZombossArena.clamp(start.position(), 5.5, 0, 0);
            List<Vec3> finalPose = null;
            HeadPose current = HeadPose.atTick(start, target, 0, headY);
            for (int tick = 0; tick <= ZombossCombat.DEATH_DURATION; tick++) {
                HeadPose next = HeadPose.atTick(start, target, tick + 1, headY);
                for (float partial : new float[] {0.0F, 0.5F}) {
                    Vec3 position = current.position().lerp(next.position(), partial);
                    float pitch = Mth.lerp(partial, current.pitch(), next.pitch());
                    var localPose = new PoseStack();
                    ZombossRoomClip.orientHead(localPose, start.yaw(), pitch);
                    AABB localRoom = ZombossArena.ROOM.move(position.scale(-1));
                    float seconds = Math.min((tick + partial) / 20F, clip.length);
                    vertices.clear();
                    for (GeoBone bone : model.topLevelBones()) {
                        ZombossGeoRenderer.applyTrack(bone, clip, seconds, 0F, 0F);
                        renderBone.invoke(null, bone, new PoseStack(), localPose, buffer, localRoom, 0, 0, -1);
                        ZombossGeoRenderer.resetBone(bone);
                    }
                    String frame = " at death tick " + tick + " + " + partial + " from " + start.position();
                    check(!vertices.isEmpty() && vertices.size() % 4 == 0, "Clipped head emits quads" + frame);
                    AABB paddedRoom = localRoom.inflate(1.0E-5);
                    check(vertices.stream().allMatch(paddedRoom::contains), "Emitted vertices are finite and inside the room" + frame);

                    if (tick < ZombossCombat.DEATH_DETONATE_TICK) {
                        var facing = ZombossCombat.Facing.angles(start.yaw(), pitch);
                        AABB bounds = (AABB) headBounds.invoke(facing, position.add(0, ZombossCombat.MOUTH_Y, 0));
                        AABB culled = ZombossArena.clipToRoom(bounds);
                        check(culled != null && ZombossArena.encloses(culled)
                                && culled.getXsize() > 0 && culled.getYsize() > 0 && culled.getZsize() > 0,
                            "Room-clipped culling bounds stay finite and nonempty" + frame);
                    }
                    if (partial == 0 && tick == Math.round(clip.length * 20F)) finalPose = List.copyOf(vertices);
                    if (partial == 0 && tick == ZombossCombat.DEATH_DURATION) {
                        check(vertices.equals(finalPose), "Death sampling holds the final pose without looping");
                    }
                }
                current = next;
            }
        }
    }

    private static void verifyGeckoAssets() throws Exception {
        GeckoLibGsonLoader loader = new GeckoLibGsonLoader();
        BakedGeoModel headModel = null;
        for (String geo : List.of("zomboss_head", "zomboss_leg", "zomboss_rv",
                "zomboss_tombstone_warding", "zomboss_tombstone_healing", "zomboss_tombstone_fury",
                "mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts")) {
            String rel = "geckolib/models/entity/" + geo + ".geo.json";
            String path = "/assets/myriad_calamity/" + rel;
            try (var stream = Objects.requireNonNull(ZombossRoomClipTest.class.getResourceAsStream(path), path);
                 var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject raw = JsonParser.parseReader(reader).getAsJsonObject();
                BakedGeoModel baked = loader.bakeGeckoLibModelFile(Identifier.fromNamespaceAndPath("myriad_calamity", rel), raw);
                if (geo.equals("zomboss_head")) headModel = baked;
                check(baked.topLevelBones().length > 0, "GeckoLib baked geo model " + geo + " has bones");
                for (var bone : baked.topLevelBones()) {
                    ZombossGeoRenderer.applyTrack(bone, null, 0.5F, 0.1F, -0.1F);
                    check(bone.frameSnapshot != null, "Bone snapshot initialized for " + geo + "/" + bone.name());
                    ZombossGeoRenderer.resetBone(bone);
                    check(bone.frameSnapshot == null, "Bone snapshot cleared for " + geo + "/" + bone.name());
                }
                if ("mutant_skeleton_parts".equals(geo)) {
                    for (String bone : List.of("pelvis", "rib", "skull", "limb", "shoulder_pad", "spine")) {
                        check(baked.getBone(bone).isPresent(), "Skeleton parts geo has bone " + bone);
                    }
                }
            }
        }

        Map<String, List<String>> expectedAnims = Map.of(
            "zomboss_head", List.of("emerge", "spit", "idle", "retract", "death"),
            "zomboss_leg", List.of("idle", "walk_step", "stomp"),
            "zomboss_rv", List.of("idle", "fly"),
            "zomboss_tombstone", List.of("emerge", "idle", "hurt"),
            "mutant_zombie", List.of("idle", "walk", "slam", "throw", "roar", "knockdown", "revive"),
            "mutant_skeleton", List.of("idle", "walk", "melee", "constrict", "shoot", "multi_shot"),
            "mutant_arrow", List.of("spin"),
            "mutant_skeleton_parts", List.of("rest")
        );
        for (var entry : expectedAnims.entrySet()) {
            String rel = "geckolib/animations/entity/" + entry.getKey() + ".animation.json";
            String path = "/assets/myriad_calamity/" + rel;
            try (var stream = Objects.requireNonNull(ZombossRoomClipTest.class.getResourceAsStream(path), path);
                 var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                JsonObject animations = json.getAsJsonObject("animations");
                if (entry.getKey().equals("zomboss_leg")) {
                    check(animations.size() == entry.getValue().size(), "Only the active Zomboss leg clips are packaged");
                }
                BakedAnimations baked = loader.bakeGeckoLibAnimationsFile(
                    Identifier.fromNamespaceAndPath("myriad_calamity", rel), json, MathParser.createWithDeduplication());
                boolean require60Hz = !entry.getKey().equals("mutant_arrow") && !entry.getKey().equals("mutant_skeleton_parts");
                for (String clip : entry.getValue()) {
                    Animation anim = baked.getAnimation(clip);
                    check(anim != null, "GeckoLib baked animation " + entry.getKey() + "/" + clip);
                    if (require60Hz && anim != null) {
                        boolean hasDenseTrack = false;
                        for (var boneAnim : anim.boneAnimations()) {
                            if (boneAnim.positionKeyFrames().xKeyframes().length >= 16
                                    || boneAnim.positionKeyFrames().yKeyframes().length >= 16
                                    || boneAnim.positionKeyFrames().zKeyframes().length >= 16
                                    || boneAnim.rotationKeyFrames().xKeyframes().length >= 16
                                    || boneAnim.rotationKeyFrames().yKeyframes().length >= 16
                                    || boneAnim.rotationKeyFrames().zKeyframes().length >= 16) {
                                hasDenseTrack = true;
                                break;
                            }
                        }
                        check(hasDenseTrack, "Animation " + entry.getKey() + "/" + clip + " must be 60Hz curve-baked");
                    }
                }
                if (entry.getKey().equals("zomboss_head")) {
                    verifyHeadDeath(Objects.requireNonNull(headModel), baked.getAnimation("death"));
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        AABB box = new AABB(0, 0, 0, 10, 10, 10);
        var surface = List.of(new Vec3(-3, 2, 4), new Vec3(4, -1, 4), new Vec3(13, 7, 4), new Vec3(6, 13, 4));
        var clipped = ZombossRoomClip.polygon(surface, box);
        check(clipped.size() > 4, "Clipping a diagonally rotated face can produce more than one quad");
        for (Vec3 v : clipped) {
            check(v.x >= 0 && v.x <= 10 && v.y >= 0 && v.y <= 10 && v.z == 4, "Vertices remain within the side walls, floor and roof");
        }
        var otherSide = List.of(new Vec3(1, 4, -2), new Vec3(9, 4, -2), new Vec3(9, 4, 14), new Vec3(1, 4, 14));
        var across = ZombossRoomClip.polygon(otherSide, box);
        check(across.size() == 4 && across.stream().allMatch(v -> v.z >= 0 && v.z <= 10), "Both depth-facing walls also clip polygons");
        check(ZombossRoomClip.polygon(surface.stream().map(v -> v.add(0, 20, 0)).toList(), box).isEmpty(),
            "Geometry entirely above the room leaves no visible surface");
        verifyTexturedClip();
        verifyRvEntranceClip();
        verifyHeadOrientation();
        verifyGeckoAssets();
        System.out.println("ZombossRoomClipTest: " + checks + " checks passed");
    }
}
