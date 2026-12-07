package net.xuwu.myriadcalamity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import net.xuwu.myriadcalamity.mutant.client.renderer.entity.BodyPartRenderer;

/** Tests the actual assembled mod JAR and verifies original GeckoLib assets and clean copyright hygiene. */
public final class ZombossPortTest {
    private static final String PACKAGE = "net/xuwu/myriadcalamity/";
    private static final String ASSETS = "assets/myriad_calamity/";
    private static final String DATA = "data/myriad_calamity/";
    private static int checks;

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }

    private static byte[] read(JarFile jar, String name) throws IOException {
        var entry = jar.getJarEntry(name);
        if (entry == null) throw new AssertionError("Missing JAR entry " + name);
        try (var stream = jar.getInputStream(entry)) { return stream.readAllBytes(); }
    }

    private static String text(JarFile jar, String name) throws IOException {
        return new String(read(jar, name), StandardCharsets.UTF_8);
    }

    private static String constants(JarFile jar, String name) throws IOException {
        return new String(read(jar, PACKAGE + name + ".class"), StandardCharsets.ISO_8859_1);
    }

    private static JsonObject json(JarFile jar, String name) throws IOException {
        return JsonParser.parseString(text(jar, name)).getAsJsonObject();
    }

    private static void license(JarFile jar) throws Exception {
        String license = text(jar, "META-INF/LICENSE").replace("\r\n", "\n");
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(license.getBytes(StandardCharsets.UTF_8)));
        check(digest.equals("4df3c306dddaaf4baffdff5ca820cc679ac8cd6dc263c6a74517783e42fa7a3b"), "The JAR includes the entire unmodified AGPL text");
        String metadata = text(jar, "META-INF/neoforge.mods.toml");
        check(metadata.contains("AGPL-3.0") || metadata.contains("GNU Affero General Public License version 3"), "Generated NeoForge metadata uses the AGPL declaration");
        check(jar.getEntry("META-INF/LICENSE-ASSETS") != null, "The JAR includes META-INF/LICENSE-ASSETS for ARR assets");
        check(!metadata.contains("puzzleslib") && !metadata.contains("mutantmonsters"), "The mod loads without either upstream dependency");
        String notices = text(jar, "META-INF/NOTICE.md");
        check(notices.contains("15e00d5b8cacfffeafc484a28743897ba03cec13") && !notices.contains("@heyitsfuzs. All Rights Reserved."),
            "The JAR preserves upstream AGPL source provenance with zero temporary ARR asset notice");
    }

    private static void combatPort(JarFile jar) throws IOException {
        String boss = constants(jar, "entity/Zomboss");
        for (String announcement : List.of("displayClientMessage", "sendOverlayMessage", "sendSystemMessage", "broadcastSystemMessage", "ClientboundSetActionBarTextPacket")) {
            check(!boss.contains(announcement), "Boss skills do not emit " + announcement);
        }
        for (String type : List.of("entity/Zomboss", "entity/Zomboss$Part", "entity/ZombossProjectile", "entity/ZombossTombstone")) {
            String bytecode = constants(jar, type);
            check(!bytecode.contains(PACKAGE + "client/") && !bytecode.contains("net.xuwu.myriadcalamity.client."),
                "No mod client package references in " + type);
            check(!bytecode.contains("net/minecraft/core/particles/") && !bytecode.contains("sendParticles")
                    && !bytecode.contains("addParticle"), "No vanilla particle references in " + type);
        }
        check(!constants(jar, "world/ZombossArena").contains("\0\7entered"), "The arena sends no entry action-bar message");
        check(constants(jar, "entity/Zomboss$Skill").contains("JUMP_SLAM") && boss.contains("jumpSlam"),
            "The packaged boss exposes and dispatches Jump Slam");
        check(jar.getEntry(PACKAGE + "entity/ZombossKick.class") == null, "The retired skill class is absent from the JAR");
        for (String type : List.of("entity/Zomboss", "entity/Zomboss$Skill", "entity/Zomboss$Part", "client/ZombossRenderer$PartRenderer")) {
            String bytecode = constants(jar, type);
            check(!bytecode.contains("kick") && !bytecode.contains("Kick") && !bytecode.contains("KICK"),
                "The retired skill has no references in " + type);
        }
        String zombie = constants(jar, "entity/MutantZombie");
        for (String action : List.of("SLAM_GROUND_ANIMATION", "THROW_ANIMATION", "ROAR_ANIMATION", "tickDeath", "ZombieResurrection", "writeSpawnData")) {
            check(zombie.contains(action), "Mutant Zombie retains " + action);
        }
        String skeleton = constants(jar, "entity/MutantSkeleton");
        for (String action : List.of("CONSTRICT_RIBS_ANIMATION", "SHOOT_ANIMATION", "MULTI_SHOT_ANIMATION", "MutantSkeletonBodyPart")) {
            check(skeleton.contains(action), "Mutant Skeleton retains " + action);
        }
        for (String name : List.of("entity/MutantZombie", "entity/MutantSkeleton", "mutant/world/entity/projectile/MutantArrow", "mutant/world/entity/MutantSkeletonBodyPart",
                "mutant/world/entity/mutant/AbstractMutantMonster", "mutant/client/renderer/entity/MutantZombieRenderer", "mutant/client/renderer/entity/MutantSkeletonRenderer")) {
            check(!constants(jar, name).contains("fuzs/puzzleslib"), "No PuzzlesLib bytecode link from " + name);
        }
    }

    private static void assets(JarFile jar) throws IOException {
        for (String name : List.of("explosion", "shockwave_ring", "warning_ring", "fire_burst", "ice_shatter",
                "steam_clash", "electric_spark", "portal_rift", "smoke_puff", "tombstone_rune",
                "gold_shockwave", "gold_wave_wall", "tornado_band")) {
            byte[] png = read(jar, ASSETS + "textures/effect/pixelfx/px_" + name + ".png");
            check(png.length > 100 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G', "Pixel effect texture packaged for " + name);
        }
        check(json(jar, ASSETS + "geckolib/animations/entity/zomboss_head.animation.json").getAsJsonObject("animations").has("death"),
            "The packaged head animation includes its death clip");
        for (String mob : List.of("mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts",
                "zomboss_head", "zomboss_leg", "zomboss_rv",
                "zomboss_tombstone_warding", "zomboss_tombstone_healing", "zomboss_tombstone_fury")) {
            byte[] png = read(jar, ASSETS + "textures/entity/" + mob + ".png");
            check(png.length > 100 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G', "Texture packaged for " + mob);
        }
        for (String geo : List.of("zomboss_head", "zomboss_leg", "zomboss_rv",
                "zomboss_tombstone_warding", "zomboss_tombstone_healing", "zomboss_tombstone_fury",
                "mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts")) {
            check(json(jar, ASSETS + "geckolib/models/entity/" + geo + ".geo.json").has("minecraft:geometry"), "GeckoLib geo packaged for " + geo);
        }
        for (String anim : List.of("zomboss_head", "zomboss_leg", "zomboss_rv", "zomboss_tombstone",
                "mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts")) {
            check(json(jar, ASSETS + "geckolib/animations/entity/" + anim + ".animation.json").has("animations"), "GeckoLib animation packaged for " + anim);
        }
        for (String forbidden : List.of(
                ASSETS + "textures/item/hulk_hammer_model0.png",
                ASSETS + "textures/item/hulk_hammer_model1.png",
                ASSETS + "textures/entity/mutant_crossbow.png")) {
            check(jar.getEntry(forbidden) == null, "Removed upstream ARR asset " + forbidden);
        }
        boolean hasUpstreamOgg = jar.stream().anyMatch(e ->
            e.getName().startsWith(ASSETS + "sounds/entity/mutant_zombie/")
            || e.getName().startsWith(ASSETS + "sounds/entity/mutant_skeleton/"));
        check(!hasUpstreamOgg, "No upstream Mutant Monsters Ogg files remain in the JAR");

        var sounds = json(jar, ASSETS + "sounds.json");
        check(!sounds.has("entity.zomboss.kick"), "The retired attack has no sound event");
        for (String footstep : List.of("entity.zomboss.step", "entity.zomboss.stomp")) {
            var variants = sounds.getAsJsonObject(footstep).getAsJsonArray("sounds");
            check(variants.size() == 2, "Both sound variants are packaged for " + footstep);
            for (var variant : variants) {
                check(variant.isJsonObject() && variant.getAsJsonObject().get("attenuation_distance").getAsInt() == 48,
                    "Footstep sample uses a 48-block attenuation distance for " + footstep);
            }
        }
        for (String locale : List.of("zh_cn", "en_us")) {
            var lang = json(jar, ASSETS + "lang/" + locale + ".json");
            for (String mob : List.of("mutant_zombie", "mutant_skeleton")) {
                check(lang.has("entity.myriad_calamity." + mob), "Translated entity " + mob + " in " + locale);
            }
            check(lang.keySet().stream().noneMatch(key -> key.startsWith("skill.myriad_calamity.zomboss_")), "No untranslated or obsolete skill announcements in " + locale);
        }
        int kindCount = 0;
        for (var entry : sounds.entrySet()) {
            if (!entry.getKey().startsWith("entity.mutant_zombie.") && !entry.getKey().startsWith("entity.mutant_skeleton.")) continue;
            kindCount++;
            var arr = entry.getValue().getAsJsonObject().getAsJsonArray("sounds");
            check(!arr.isEmpty(), "Non-empty sound mapping for " + entry.getKey());
            for (var sound : arr) {
                var obj = sound.getAsJsonObject();
                String eventName = obj.get("name").getAsString();
                check("event".equals(obj.get("type").getAsString()) && eventName.startsWith("minecraft:"),
                    "Vanilla sound event mapping for " + entry.getKey() + " -> " + eventName);
            }
        }
        check(kindCount == 10, "Both entities have their full sound sets");
        int zombossSoundCount = 0;
        for (var entry : sounds.entrySet()) {
            if (!entry.getKey().equals("music.zomboss_battle") && !entry.getKey().startsWith("entity.zomboss.")) continue;
            zombossSoundCount++;
            for (var sound : entry.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String path = sound.isJsonPrimitive() ? sound.getAsString() : sound.getAsJsonObject().get("name").getAsString();
                check(path.startsWith("myriad_calamity:"), "Zomboss sound path " + path);
                byte[] bytes = read(jar, ASSETS + "sounds/" + path.substring(path.indexOf(':') + 1) + ".ogg");
                check(new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("OggS"), "Valid Ogg for " + path);
            }
        }
        check(zombossSoundCount == 16, "Dr. Zomboss has full battle music and 15 SFX entries");
        check(json(jar, DATA + "loot_table/entities/mutant_zombie.json").toString().contains("myriad_calamity:hulk_hammer"), "Zombie death retains its reward");
        for (String name : List.of("limb", "pelvis", "rib", "shoulder_pad", "skull")) {
            check(json(jar, DATA + "loot_table/entities/mutant_skeleton/" + name + ".json").toString().contains("myriad_calamity:mutant_skeleton_" + name),
                "Skeleton fragment reward " + name);
        }
        for (String model : List.of("mutant_skeleton_limb", "mutant_skeleton_pelvis", "mutant_skeleton_rib",
                "mutant_skeleton_shoulder_pad", "mutant_skeleton_skull", "hulk_hammer", "challenge_letter")) {
            var textures = json(jar, ASSETS + "models/item/" + model + ".json").getAsJsonObject("textures");
            for (var entry : textures.entrySet()) {
                String texture = entry.getValue().getAsString();
                if (texture.startsWith("#")) continue;
                check(texture.startsWith("myriad_calamity:") && jar.getEntry(ASSETS + "textures/"
                    + texture.substring(texture.indexOf(':') + 1) + ".png") != null, "Packaged original texture " + texture + " for " + model);
            }
        }
    }

    private static void steveAssets(JarFile jar) throws IOException {
        var egg = json(jar, ASSETS + "models/item/steve_spawn_egg.json");
        check(egg.get("parent").getAsString().equals("minecraft:item/template_spawn_egg"),
            "Steve's packaged spawn egg uses the vanilla model template");
        for (String entity : List.of("SteveBoss", "SteveFishingHook", "StevePearl")) {
            String bytecode = constants(jar, "entity/" + entity);
            check(!bytecode.contains("net/minecraft/client/"), "Common Steve entity has no client dependency: " + entity);
        }
        for (String locale : List.of("en_us", "zh_cn")) {
            var lang = json(jar, ASSETS + "lang/" + locale + ".json");
            for (String key : List.of("entity.myriad_calamity.steve", "boss.myriad_calamity.steve",
                    "item.myriad_calamity.steve_spawn_egg", "entity.myriad_calamity.steve_fishing_hook",
                    "entity.myriad_calamity.steve_pearl")) {
                String translation = lang.get(key).getAsString();
                check(!translation.isBlank() && !translation.contains("?"), "Valid Steve translation " + locale + ": " + key);
            }
        }
    }

    private static void models() {
        Set<String> validBones = Set.of("pelvis", "rib", "skull", "spine", "limb", "shoulder_pad");
        for (int i = 0; i <= 30; i++) {
            String bone = BodyPartRenderer.boneForPart(i);
            check(validBones.contains(bone), "Valid original bone mapping for skeleton fragment " + i + " -> " + bone);
        }
    }

    public static void main(String[] args) throws Exception {
        try (var jar = new JarFile(Path.of(args[0]).toFile())) {
            license(jar);
            combatPort(jar);
            assets(jar);
            steveAssets(jar);
        }
        models();
        System.out.println("ZombossPortTest: " + checks + " checks passed");
    }
}
