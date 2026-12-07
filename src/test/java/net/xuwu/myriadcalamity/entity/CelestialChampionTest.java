package net.xuwu.myriadcalamity.entity;

import com.geckolib.animation.state.EasingState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.xuwu.myriadcalamity.client.AnimationPlayback;
import net.xuwu.myriadcalamity.client.BattleMusicRules;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.world.CelestialLunarPlatform;

/** Standalone verification suite for Celestial Champion rules, v7 meshes, animations, and music on 26.1.2. */
public final class CelestialChampionTest {
    private static int checks = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
        checks++;
    }

    private static void collectBoneNames(JsonArray bones, Set<String> out) {
        for (JsonElement elem : bones) {
            JsonObject b = elem.getAsJsonObject();
            out.add(b.get("name").getAsString());
            if (b.has("children")) {
                collectBoneNames(b.getAsJsonArray("children"), out);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. 3-Phase HP split (320 / 400 / 480 = 1200)
        float p1 = CelestialChampionCombat.phaseMaxHealth(1200.0F, CelestialChampionCombat.PHASE_1);
        float p2 = CelestialChampionCombat.phaseMaxHealth(1200.0F, CelestialChampionCombat.PHASE_2);
        float p3 = CelestialChampionCombat.phaseMaxHealth(1200.0F, CelestialChampionCombat.PHASE_3);
        check(p1 == 320.0F && p2 == 400.0F && p3 == 480.0F, "Default 3-phase HP split must be 320/400/480");
        check(p1 + p2 + p3 == 1200.0F, "Default 3-phase HP sum must equal 1200");

        // 2. Uniform 1.0x damage multiplier & Phase 3 grander scale
        check(CelestialChampionCombat.ENTITY_DAMAGE_MULTIPLIER == 1.0F, "Uniform 1.0x entity damage multiplier");
        check(CelestialChampionCombat.PHASE_3_SCALE > 1.3F, "Phase 3 visual & hitbox scale must be noticeably larger");
        check(Math.abs(CelestialChampionCombat.moveDamage(10.0F, 1.4F) - 14.0F) < 1e-4F, "Roll damage 1.4x");

        // 3. Phase 1 shell triggers & pickaxe bonus
        check(!CelestialChampionCombat.shouldTriggerP1Shield(260.0F, 320.0F, 0), "No shield above 75%");
        check(CelestialChampionCombat.shouldTriggerP1Shield(240.0F, 320.0F, 0), "1st shield at 75%");
        check(CelestialChampionCombat.shouldTriggerP1Shield(160.0F, 320.0F, 1), "2nd shield at 50%");
        check(CelestialChampionCombat.shouldTriggerP1Shield(80.0F, 320.0F, 2), "3rd shield at 25%");
        check(!CelestialChampionCombat.shouldTriggerP1Shield(20.0F, 320.0F, 3), "Max 3 shields in P1");
        check(CelestialChampionCombat.shieldDamageMultiplier(false) == 0.20F, "Normal hit 80% absorbed");
        check(CelestialChampionCombat.shieldDamageMultiplier(true) == 0.50F, "Pickaxe hit 50% absorbed");
        check(CelestialChampionCombat.p1ShellGestaltCount(1.0F) == 10, "Full HP shell gestalt count = 10");
        check(CelestialChampionCombat.p1ShellGestaltCount(0.0F) == 20, "Low HP shell gestalt count = 20");
        double spiralStart = CelestialChampionCombat.p1SpiralGestaltAngle(0.0D, 0, 14);
        double spiralEnd = CelestialChampionCombat.p1SpiralGestaltAngle(0.0D, 13, 14);
        check(spiralEnd - spiralStart > Math.PI * 3.0D, "P1 spiral gestalts must sweep omnidirectionally (>1.5 full turns)");
        check(CelestialChampionCombat.p1SpiralGestaltSpawnTick(0) < CelestialChampionCombat.p1SpiralGestaltSpawnTick(1)
            && CelestialChampionCombat.p1SpiralGestaltSpawnTick(5) < CelestialChampionCombat.p1SpiralGestaltSpawnTick(6),
            "P1 spiral gestalts must spawn and lunge sequentially in staggered order");
        check(CelestialChampionCombat.P1_SEISMIC_WAVE_MAX_RADIUS >= 10.0F && CelestialChampionCombat.P1_SEISMIC_WAVE_TICKS >= 12,
            "P1 Tantrum seismic wave must expand across a large radius");
        check(!MyriadConfig.DEFAULT_CELESTIAL_SHOW_INDICATORS && !MyriadConfig.showCelestialAttackIndicators(),
            "Celestial Champion ground telegraph indicators must default to off");
        check(MyriadConfig.DEFAULT_CELESTIAL_GENERATE_PLATFORM && MyriadConfig.generateCelestialLunarPlatform(),
            "Celestial Champion summon lunar platform must default to enabled");

        // 3b. Enlightening Meteor Trap analytical 120-FPS drop curve
        float hBefore = CelestialChampionCombat.trapDropOffsetY(6.5F, 14, 6, 26.0F);
        float hStart = CelestialChampionCombat.trapDropOffsetY(14.0F, 14, 6, 26.0F);
        float hMid = CelestialChampionCombat.trapDropOffsetY(17.0F, 14, 6, 26.0F);
        float hLate = CelestialChampionCombat.trapDropOffsetY(19.0F, 14, 6, 26.0F);
        float hLand = CelestialChampionCombat.trapDropOffsetY(20.0F, 14, 6, 26.0F);
        check(hBefore == 26.0F && hStart == 26.0F, "Trap holds overhead during vertical skybeam telegraph");
        check(hStart > hMid && hMid > hLate && hLate > hLand && hLand == 0.0F,
            "Trap drops strictly monotonically and smoothly from 26 blocks to ground");
        check((hStart - hMid) < (hMid - hLand), "Trap fall accelerates downward under quadratic gravity");

        // 3c. Compact progressive Lunar Ground Platform geometry & sweep ordering
        check(CelestialLunarPlatform.RADIUS >= 14 && CelestialLunarPlatform.RADIUS <= 20, "Lunar platform must remain compact");
        int sBack = CelestialLunarPlatform.sliceIndexForColumn(-16, 0, 1.0D, 0.0D);
        int sMid = CelestialLunarPlatform.sliceIndexForColumn(0, 0, 1.0D, 0.0D);
        int sFront = CelestialLunarPlatform.sliceIndexForColumn(16, 0, 1.0D, 0.0D);
        check(sBack == 0 && sBack < sMid && sMid < sFront && sFront == CelestialLunarPlatform.SWEEP_TICKS - 1,
            "Lunar platform must sweep progressively from boss side toward player side");
        int insideCols = 0;
        for (int dx = -CelestialLunarPlatform.RADIUS; dx <= CelestialLunarPlatform.RADIUS; dx++) {
            for (int dz = -CelestialLunarPlatform.RADIUS; dz <= CelestialLunarPlatform.RADIUS; dz++) {
                if (CelestialLunarPlatform.isInsidePlatform(dx, dz)) {
                    insideCols++;
                    int slIdx = CelestialLunarPlatform.sliceIndexForColumn(dx, dz, 0.6D, 0.8D);
                    check(slIdx >= 0 && slIdx < CelestialLunarPlatform.SWEEP_TICKS, "Slice index within sweep bounds");
                }
            }
        }
        check(insideCols > 800 && insideCols < 1100, "Compact circular platform column count expected (~900)");

        // 3d. One-way lunar barrier & Gestalt smooth lunge ramp
        check(!CelestialLunarPlatform.nextConfinedState(20.0 * 20.0, false), "Outside player is not confined yet");
        check(CelestialLunarPlatform.nextConfinedState(14.0 * 14.0, false), "Player stepping inside becomes confined");
        check(CelestialLunarPlatform.nextConfinedState(18.5 * 18.5, true), "Confined player crossing rim stays confined");
        check(!CelestialLunarPlatform.nextConfinedState(105.0 * 105.0, true), "Respawned player far away releases confinement");
        double[] clamped = CelestialLunarPlatform.clampInsideBarrier(10.0, 20.0, 30.0, 20.0, CelestialLunarPlatform.BARRIER_INNER_RADIUS);
        check(Math.abs(Math.hypot(clamped[0] - 10.0, clamped[1] - 20.0) - CelestialLunarPlatform.BARRIER_INNER_RADIUS) < 1e-4,
            "Barrier clamp must pull escaping entity back cleanly to inner radius");
        float g0 = CelestialChampionCombat.gestaltLungeRamp(0.0F);
        float g1 = CelestialChampionCombat.gestaltLungeRamp(1.0F);
        float g3 = CelestialChampionCombat.gestaltLungeRamp(3.0F);
        float g5 = CelestialChampionCombat.gestaltLungeRamp(5.0F);
        check(g0 == 0.0F && g1 > 0.2F && g1 < g3 && g3 < g5 && Math.abs(g5 - 1.0F) < 1e-5F,
            "Gestalt lunge velocity must ramp up smoothly over 5 ticks");

        // 4. Phase 2 spike wall, V-wedge, anti-cheese
        double[][] wall = CelestialChampionCombat.spikeWallLocalOffsets(7);
        check(wall.length == 7 && wall[0][0] == 0.0D && wall[0][1] == 0.0D, "Spike wall center at origin");
        check(wall[1][0] > 0 && wall[2][0] < 0 && wall[1][1] < 0, "Spike wall forms symmetric V chevron");
        double[][] wedge = CelestialChampionCombat.gestaltWedgeLocalOffsets(5);
        check(wedge.length == 5 && wedge[3][0] > wedge[1][0], "Gestalt wedge expands outward");
        check(!CelestialChampionCombat.shouldTriggerAntiCheese(64, 66, false, 60), "No anti-cheese on flat ground");
        check(CelestialChampionCombat.shouldTriggerAntiCheese(64, 68.5, false, 50), "Anti-cheese on high pillar");
        check(CelestialChampionCombat.shouldTriggerAntiCheese(64, 64, true, 50), "Anti-cheese over water");

        // 5. Phase 3 Tri-Beam, Tri-Sweep & 3-Act Supernova Ultimate geometry
        double[] beams = CelestialChampionCombat.triBeamAngles(0.0D);
        check(beams.length == 3 && Math.abs(beams[1] - Math.PI / 5.0D) < 1e-6 && Math.abs(beams[2] + Math.PI / 5.0D) < 1e-6,
            "Tri-Beam angles must be 0, +36deg, -36deg");
        double[] sweepClose = CelestialChampionCombat.triSweepRadii(4.0D);
        double[] sweepFar = CelestialChampionCombat.triSweepRadii(9.0D);
        check(sweepClose.length == 2, "Close sweep spawns 2 concentric arcs");
        check(sweepFar.length == 3 && Math.abs(sweepFar[2] - 4.5D) < 1e-6, "Far sweep spawns 3 concentric arcs");
        check(CelestialChampionCombat.p3StormDamageMultiplier() < 0.70F && CelestialChampionCombat.p3StormDamageMultiplier() > 0.30F,
            "P3 Ultimate ritual aegis must grant meaningful non-invulnerable damage reduction");
        check(CelestialChampionCombat.P3_STORM_ASCEND_END < CelestialChampionCombat.P3_STORM_SUPERNOVA_START
            && CelestialChampionCombat.P3_STORM_SUPERNOVA_START < CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE
            && CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE < CelestialChampionCombat.P3_STORM_MAX_TICKS,
            "P3 Ultimate 3-act timeline must be strictly ordered");
        double[] cross0 = CelestialChampionCombat.p3StormCrossAngles(0.0D, 0);
        double[] cross1 = CelestialChampionCombat.p3StormCrossAngles(0.0D, 1);
        check(cross0.length == 4 && Math.abs(cross0[1] - cross0[0] - Math.PI * 0.5D) < 1e-6,
            "P3 Ultimate cross lasers must form 4 orthogonal rays");
        check(Math.abs((cross1[0] - cross0[0]) - Math.toRadians(35.0D)) < 1e-6,
            "P3 Ultimate cross lasers must rotate +35 degrees each wave");
        double[] nova6 = CelestialChampionCombat.p3StormSupernovaAngles(0.0D);
        check(nova6.length == 6 && Math.abs((nova6[1] - nova6[0]) - (Math.PI / 3.0D)) < 1e-6,
            "P3 Ultimate Supernova finale must fire 6 evenly spaced hexagram laser rays");

        // 6. Drowsiness stack -> Trance -> Immunity
        var d1 = CelestialChampionCombat.nextDrowsinessState(0, false);
        var d2 = CelestialChampionCombat.nextDrowsinessState(1, false);
        var d3 = CelestialChampionCombat.nextDrowsinessState(2, false);
        var dImm = CelestialChampionCombat.nextDrowsinessState(0, true);
        check(d1.applied() && d1.newStacks() == 1 && !d1.triggeredTrance(), "Stack 1");
        check(d2.applied() && d2.newStacks() == 2 && !d2.triggeredTrance(), "Stack 2");
        check(d3.applied() && d3.newStacks() == 3 && d3.triggeredTrance(), "Stack 3 triggers Trance");
        check(!dImm.applied(), "Immunity prevents stun-lock");

        // 7. Enlightened Crown proc rules
        check(CelestialChampionCombat.canCrownProc(15.0F, 20.0F, 100, 100), "Crown procs at exactly 75% HP");
        check(!CelestialChampionCombat.canCrownProc(14.9F, 20.0F, 100, 100), "Crown does not proc below 75% HP");
        check(!CelestialChampionCombat.canCrownProc(20.0F, 20.0F, 99, 100), "Crown respects 1.5s cooldown");

        // 8. DST two-act phase transition & animation state mapping
        check(CelestialChampionCombat.isTransitionState(CelestialChampionCombat.STATE_TRANSITION), "Rupture is transition");
        check(CelestialChampionCombat.isTransitionState(CelestialChampionCombat.STATE_TRANSITION_EMERGE), "Emerge is transition");
        check(!CelestialChampionCombat.isTransitionState(CelestialChampionCombat.STATE_IDLE), "Idle is not transition");
        check("phase_break".equals(CelestialChampionCombat.animationForState(1, CelestialChampionCombat.STATE_TRANSITION, false)), "P1 break clip");
        check("spawn".equals(CelestialChampionCombat.animationForState(2, CelestialChampionCombat.STATE_TRANSITION_EMERGE, false)), "P2 emerge clip");
        check("phase_break".equals(CelestialChampionCombat.animationForState(2, CelestialChampionCombat.STATE_TRANSITION, false)), "P2 break clip");
        check("spawn".equals(CelestialChampionCombat.animationForState(3, CelestialChampionCombat.STATE_TRANSITION_EMERGE, false)), "P3 emerge clip");
        check("beam_charge".equals(CelestialChampionCombat.animationForState(3, CelestialChampionCombat.STATE_P3_TRI_BEAM, 10, false)), "P3 beam charge clip");
        check("beam_fire".equals(CelestialChampionCombat.animationForState(3, CelestialChampionCombat.STATE_P3_TRI_BEAM, 23, false)), "P3 beam fire clip");

        // 8b. Monotonic action clock & AnimationPlayback smoothness
        check(CelestialChampionCombat.actionAgeTicks(100L, 102L, 0.5F) == 0.0F, "Action age clamps client lag safely to 0");
        float tA = CelestialChampionCombat.actionAgeTicks(100L, 90L, 0.99F);
        float tB = CelestialChampionCombat.actionAgeTicks(101L, 90L, 0.00F);
        float tC = CelestialChampionCombat.actionAgeTicks(101L, 90L, 0.01F);
        check(tA < tB && tB < tC && (tB - tA) < 0.02F, "Action age must advance strictly monotonically across tick boundary");
        AnimationPlayback pb = new AnimationPlayback();
        Map<String, AnimationPlayback.Pose> poseA = Map.of("body_pivot", new AnimationPlayback.Pose(new float[]{0, -20, 0}, new float[]{0, 0, 0}, new float[]{1, 1, 1}));
        Map<String, AnimationPlayback.Pose> poseB = Map.of("body_pivot", new AnimationPlayback.Pose(new float[]{0, 0, 0}, new float[]{0, 0, 0}, new float[]{1, 1, 1}));
        pb.apply("3:99:spawn:100", 47.0F, 0.0F, poseA);
        pb.apply("3:99:spawn:100", 48.0F, 0.0F, poseA);
        var startBlend = pb.apply("3:idle:idle", 48.25F, 7.0F, poseB).get("body_pivot");
        var midBlend = pb.apply("3:idle:idle", 51.75F, 7.0F, poseB).get("body_pivot");
        check(startBlend != null && Math.abs(startBlend.position()[1] - (-20.0F)) < 1e-4F,
            "First frame after blendTicks=0 clip must start from previous pose instead of snapping");
        check(midBlend != null && Math.abs(midBlend.position()[1] - (-10.0F)) < 1e-3F,
            "Midpoint after blendTicks=0 clip must cross-fade smoothly to -10.0");

        // 9. BattleMusicRules 3-phase transitions
        check(!BattleMusicRules.restartCelestialTrack(true, true, true, 1, 1), "Same phase keeps playing");
        check(BattleMusicRules.restartCelestialTrack(true, true, true, 1, 2), "Phase 1->2 switches track");
        check(BattleMusicRules.restartCelestialTrack(true, true, true, 2, 3), "Phase 2->3 switches track");

        // 10. Asset integrity check (GeckoLib 5 layout in geckolib/animations/entity/)
        Path res = Path.of("src/main/resources/assets/myriad_calamity");
        GeckoLibGsonLoader loader = new GeckoLibGsonLoader();
        Map<String, Set<String>> requiredClips = Map.of(
            "celestial_champion_p1", Set.of("idle", "walk", "roll_windup", "roll", "roll_slam", "tantrum", "shield", "spawn", "phase_break"),
            "celestial_champion_p2", Set.of("idle", "walk", "chop", "spike_stab", "spin_windup", "spin", "summon_slam", "spawn", "phase_break"),
            "celestial_champion_p3", Set.of("idle", "move", "stab", "beam_charge", "beam_fire", "sweep_fire", "skybeam", "summon_ritual", "spawn", "death"),
            "celestial_spike", Set.of("emerge", "idle", "break"),
            "celestial_trap", Set.of("idle", "pulse"),
            "celestial_gestalt", Set.of("fly"),
            "celestial_gestalt_guard", Set.of("fly"),
            "enlightened_crown", Set.of("orbit")
        );
        for (var entry : requiredClips.entrySet()) {
            String m = entry.getKey();
            Path mesh = res.resolve("mesh/" + m + ".json");
            String animRel = "geckolib/animations/entity/" + m + ".animation.json";
            Path anim = res.resolve(animRel);
            Path tex = res.resolve("textures/entity/" + m + ".png");
            check(Files.isRegularFile(mesh), "Missing mesh: " + mesh);
            check(Files.isRegularFile(anim), "Missing anim: " + anim);
            check(Files.isRegularFile(tex), "Missing texture: " + tex);

            JsonObject meshJson = JsonParser.parseString(Files.readString(mesh, StandardCharsets.UTF_8)).getAsJsonObject();
            check(meshJson.has("bones") && !meshJson.getAsJsonArray("bones").isEmpty(), "Empty mesh bones: " + m);
            if ("celestial_champion_p3".equals(m)) {
                Set<String> bones = new HashSet<>();
                collectBoneNames(meshJson.getAsJsonArray("bones"), bones);
                check(bones.contains("head_anchor"), "P3 mesh must expose head_anchor bone for flame head");
                check(bones.contains("shader_head_preview"), "P3 mesh must expose shader_head_preview bone");
            }

            JsonObject animJson = JsonParser.parseString(Files.readString(anim, StandardCharsets.UTF_8)).getAsJsonObject();
            BakedAnimations baked = loader.bakeGeckoLibAnimationsFile(
                Identifier.fromNamespaceAndPath("myriad_calamity", animRel), animJson, MathParser.createWithDeduplication());
            for (String clipName : entry.getValue()) {
                Animation animClip = baked.getAnimation(clipName);
                check(animClip != null, "GeckoLib failed to bake clip " + m + "/" + clipName);
                verifyClip120HzSmoothness(m + "/" + clipName, animClip);
            }
            if ("celestial_champion_p3".equals(m)) {
                verifySmoothCubicEase("p3/idle/body_pivot.y", baked.getAnimation("idle"), "body_pivot", false, 1);
            }
            if ("celestial_champion_p1".equals(m)) {
                verifyConstantSpin("p1/roll/body_pivot.x", baked.getAnimation("roll"), "body_pivot", 0, 360.0);
            }
            if ("celestial_champion_p2".equals(m)) {
                verifyConstantSpin("p2/spin/body_pivot.y", baked.getAnimation("spin"), "body_pivot", 1, 360.0);
            }
        }

        check(Files.isRegularFile(res.resolve("textures/entity/celestial_gestalt_vfx.png")), "Missing DST gestalt VFX texture");
        check(Files.isRegularFile(res.resolve("textures/entity/celestial_gestalt_guard_vfx.png")), "Missing DST gestalt guard VFX texture");
        check(Files.isRegularFile(res.resolve("textures/item/lan_broadcast.png")), "Missing Broadcast Tower icon");
        check(Files.isRegularFile(res.resolve("equipment/enlightened_lunar.json")), "Missing 26.1.2 equipment definition");
        check(Files.isRegularFile(res.resolve("textures/entity/equipment/humanoid/enlightened_lunar.png")), "Missing 26.1.2 humanoid armor texture");
        for (String id : new String[]{"celestial_orb", "enlightened_crown", "moonglass_shard", "charged_moonglass", "celestial_champion_spawn_egg"}) {
            check(Files.isRegularFile(res.resolve("items/" + id + ".json")), "Missing 26.1.2 item client def: " + id);
        }

        for (int p = 1; p <= 3; p++) {
            Path ogg = res.resolve("sounds/music/celestial_champion_phase" + p + ".ogg");
            check(Files.isRegularFile(ogg) && Files.size(ogg) > 100_000, "Missing/tiny phase music: " + ogg);
        }
        JsonObject sounds = JsonParser.parseString(Files.readString(res.resolve("sounds.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        check(sounds.has("music.celestial_champion_phase1") && sounds.has("music.celestial_champion_phase3"), "sounds.json valid");
        JsonObject zh = JsonParser.parseString(Files.readString(res.resolve("lang/zh_cn.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject en = JsonParser.parseString(Files.readString(res.resolve("lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        check(zh.has("entity.myriad_calamity.celestial_champion") && en.has("entity.myriad_calamity.celestial_champion"), "lang valid");

        System.out.println("CelestialChampionTest: " + checks + " checks passed");
    }

    private static double sampleAxis(Keyframe[] frames, double[] times, double secTime, double fallback) {
        if (frames.length == 0) return fallback;
        if (secTime <= times[0]) return frames[0].endValue().get(null);
        int last = times.length - 1;
        if (secTime >= times[last]) return frames[last].endValue().get(null);
        int index = Arrays.binarySearch(times, secTime);
        if (index >= 0) return frames[index].endValue().get(null);
        index = -index - 1;
        Keyframe frame = frames[index];
        double elapsed = secTime - times[index - 1];
        double progress = frame.length() == 0 ? 0.0 : elapsed / frame.length();
        return new EasingState(frame.easingType(), frame.easingArgs(), progress, frame.startValue().get(null), frame.endValue().get(null)).interpolate(null);
    }

    private static double[] buildTimes(Keyframe[] frames) {
        double[] times = new double[frames.length];
        for (int i = 0; i < frames.length; i++) {
            times[i] = frames[i].startTime();
        }
        return times;
    }

    private static Keyframe[] axisFrames(KeyframeStack stack, int axis) {
        return switch (axis) {
            case 0 -> stack.xKeyframes();
            case 1 -> stack.yKeyframes();
            default -> stack.zKeyframes();
        };
    }

    private static void verifyClip120HzSmoothness(String label, Animation clip) {
        double lenSec = clip.length();
        check(lenSec > 0.0, label + " must have positive duration");
        int steps = Math.max(12, (int) Math.ceil(lenSec * 120.0));
        boolean anyBakedDense = false;
        for (BoneAnimation bone : clip.boneAnimations()) {
            for (int kind = 0; kind < 2; kind++) {
                KeyframeStack stack = kind == 0 ? bone.positionKeyFrames() : bone.rotationKeyFrames();
                for (int axis = 0; axis < 3; axis++) {
                    Keyframe[] frames = axisFrames(stack, axis);
                    if (frames.length <= 1) continue;
                    if (frames.length >= 16) anyBakedDense = true;
                    double[] times = buildTimes(frames);
                    double prev = sampleAxis(frames, times, 0.0, 0.0);
                    double maxStep = 0.0;
                    for (int s = 1; s <= steps; s++) {
                        double cur = sampleAxis(frames, times, (lenSec * s) / steps, 0.0);
                        check(Double.isFinite(cur), label + "/" + bone.boneName() + " non-finite value");
                        double d = Math.abs(cur - prev);
                        if (d > maxStep) maxStep = d;
                        prev = cur;
                    }
                    double limit = kind == 0 ? 3.0 : Math.toRadians(12.0);
                    check(maxStep < limit, label + "/" + bone.boneName() + " had 120Hz jump " + maxStep);
                }
            }
        }
        check(anyBakedDense, label + " must have 60Hz baked dense tracks (not sparse linear keys)");
    }

    private static void verifySmoothCubicEase(String label, Animation clip, String boneName, boolean isRotation, int axis) {
        BoneAnimation bone = Arrays.stream(clip.boneAnimations()).filter(b -> boneName.equals(b.boneName())).findFirst().orElseThrow();
        Keyframe[] frames = axisFrames(isRotation ? bone.rotationKeyFrames() : bone.positionKeyFrames(), axis);
        double[] times = buildTimes(frames);
        double mid = clip.length() * 0.25;
        double apex = clip.length() * 0.50;
        double dt = 1.0 / 120.0;
        double midVel = Math.abs(sampleAxis(frames, times, mid + dt, 0.0) - sampleAxis(frames, times, mid - dt, 0.0));
        double apexVel = Math.abs(sampleAxis(frames, times, apex + dt, 0.0) - sampleAxis(frames, times, apex, 0.0));
        check(midVel > 0.05 && apexVel < midVel * 0.15,
            label + " must exhibit smooth zero-slope cubic apex easing (midVel=" + midVel + ", apexVel=" + apexVel + ")");
    }

    private static void verifyConstantSpin(String label, Animation clip, String boneName, int axis, double expectedDeg) {
        BoneAnimation bone = Arrays.stream(clip.boneAnimations()).filter(b -> boneName.equals(b.boneName())).findFirst().orElseThrow();
        Keyframe[] frames = axisFrames(bone.rotationKeyFrames(), axis);
        double[] times = buildTimes(frames);
        int steps = 60;
        double expectedStep = Math.toRadians(expectedDeg) / steps;
        double prev = sampleAxis(frames, times, 0.0, 0.0);
        for (int s = 1; s <= steps; s++) {
            double cur = sampleAxis(frames, times, (clip.length() * s) / steps, 0.0);
            check(Math.abs((cur - prev) - expectedStep) < 1e-3,
                label + " spin rate wobble at step " + s + ": delta=" + Math.toDegrees(cur - prev));
            prev = cur;
        }
    }
}
