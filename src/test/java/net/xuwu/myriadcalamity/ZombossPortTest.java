package net.xuwu.myriadcalamity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarFile;
import net.minecraft.network.FriendlyByteBuf;
import net.xuwu.myriadcalamity.mutant.client.renderer.entity.BodyPartRenderer;
import net.xuwu.myriadcalamity.network.PixelFxNetwork.PixelFxPacket;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.SourceInterpreter;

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

    // In the production JAR ForgeGradle remaps inherited Minecraft method names to SRG.
    private static String devConstants(String name) throws IOException {
        try (var stream = ZombossPortTest.class.getClassLoader().getResourceAsStream(PACKAGE + name + ".class")) {
            if (stream == null) throw new AssertionError("Missing compiled class " + name);
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    private static JsonObject json(JarFile jar, String name) throws IOException {
        return JsonParser.parseString(text(jar, name)).getAsJsonObject();
    }

    private static void license(JarFile jar) throws Exception {
        String license = text(jar, "META-INF/LICENSE").replace("\r\n", "\n");
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(license.getBytes(StandardCharsets.UTF_8)));
        check(digest.equals("4df3c306dddaaf4baffdff5ca820cc679ac8cd6dc263c6a74517783e42fa7a3b"), "The JAR includes the entire unmodified AGPL text");
        String metadata = text(jar, "META-INF/mods.toml");
        check(metadata.contains("AGPL-3.0") || metadata.contains("license = \"GNU Affero General Public License version 3\""), "Generated Forge metadata uses the AGPL declaration");
        check(jar.getEntry("META-INF/LICENSE-ASSETS") != null, "The JAR includes META-INF/LICENSE-ASSETS for ARR assets");
        check(!metadata.contains("puzzleslib") && !metadata.contains("mutantmonsters"), "The mod loads without either upstream dependency");
        String notices = text(jar, "META-INF/NOTICE.md");
        check(notices.contains("15e00d5b8cacfffeafc484a28743897ba03cec13") && !notices.contains("@heyitsfuzs. All Rights Reserved."),
            "The JAR preserves upstream AGPL source provenance with zero temporary ARR asset notice");
    }

    private static void combatPort(JarFile jar) throws IOException {
        String boss = devConstants("entity/Zomboss");
        for (String announcement : List.of("displayClientMessage", "sendSystemMessage", "broadcastSystemMessage", "ClientboundSetActionBarTextPacket")) {
            check(!boss.contains(announcement), "Boss skills do not emit " + announcement);
        }
        for (String type : List.of("entity/Zomboss", "entity/Zomboss$Part", "entity/ZombossProjectile", "entity/ZombossTombstone")) {
            String bytecode = devConstants(type);
            check(!bytecode.contains("net/minecraft/core/particles/") && !bytecode.contains("sendParticles")
                    && !bytecode.contains("addParticle"), "No vanilla particle references in " + type);
        }
        for (String type : List.of("MyriadCalamity", "world/PixelFx", "network/PixelFxNetwork", "network/PixelFxNetwork$PixelFxPacket",
                "entity/Zomboss", "entity/Zomboss$Part", "entity/ZombossProjectile", "entity/ZombossTombstone")) {
            String bytecode = constants(jar, type);
            check(!bytecode.contains(PACKAGE + "client/") && !bytecode.contains("net/minecraft/client/")
                    && !bytecode.contains("net/minecraftforge/client/"), "No client class references in " + type);
        }
        check(!constants(jar, "world/ZombossArena").contains("\0\7entered"), "The arena sends no entry action-bar message");
        check(constants(jar, "entity/Zomboss$Skill").contains("JUMP_SLAM") && constants(jar, "entity/Zomboss").contains("jumpSlam"),
            "The packaged boss exposes and dispatches Jump Slam");
        check(jar.getEntry(PACKAGE + "entity/ZombossKick.class") == null, "The retired skill class is absent from the JAR");
        for (String type : List.of("entity/Zomboss", "entity/Zomboss$Skill", "entity/Zomboss$Part", "client/ZombossRenderer$PartRenderer")) {
            String bytecode = constants(jar, type);
            check(!bytecode.contains("kick") && !bytecode.contains("Kick") && !bytecode.contains("KICK"),
                "The retired skill has no references in " + type);
        }
        String zombie = devConstants("entity/MutantZombie");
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
        check(json(jar, ASSETS + "animations/entity/zomboss_head.animation.json").getAsJsonObject("animations").has("death"),
            "The packaged head animation includes its death clip");
        for (String locale : List.of("en_us", "zh_cn")) {
            var translations = json(jar, ASSETS + "lang/" + locale + ".json");
            check(!translations.has("message.myriad_calamity.zomboss_entered"), "No entry announcement for " + locale);
            check(translations.get("message.myriad_calamity.zomboss_victory").getAsString().contains("20"),
                "The victory message describes the 20-second exit for " + locale);
        }
        for (String mob : List.of("mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts",
                "zomboss_head", "zomboss_leg", "zomboss_rv", "zomboss_palette",
                "zomboss_tombstone_warding", "zomboss_tombstone_healing", "zomboss_tombstone_fury")) {
            byte[] png = read(jar, ASSETS + "textures/entity/" + mob + ".png");
            check(png.length > 8 && HexFormat.of().formatHex(png, 0, 8).equals("89504e470d0a1a0a"),
                "Texture packaged for " + mob);
        }
        for (String geo : List.of("zomboss_head", "zomboss_leg", "zomboss_rv",
                "zomboss_tombstone_warding", "zomboss_tombstone_healing", "zomboss_tombstone_fury",
                "mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts")) {
            check(json(jar, ASSETS + "geo/entity/" + geo + ".geo.json").has("minecraft:geometry"), "GeckoLib geo packaged for " + geo);
        }
        for (String anim : List.of("zomboss_head", "zomboss_leg", "zomboss_rv", "zomboss_tombstone",
                "mutant_zombie", "mutant_skeleton", "mutant_arrow", "mutant_skeleton_parts")) {
            check(json(jar, ASSETS + "animations/entity/" + anim + ".animation.json").has("animations"), "GeckoLib animation packaged for " + anim);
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
                check(lang.has("item.myriad_calamity." + mob + "_spawn_egg"), "Translated spawn egg for " + mob + " in " + locale);
            }
            check(lang.keySet().stream().noneMatch(key -> key.startsWith("skill.myriad_calamity.zomboss_")), "No untranslated or obsolete skill announcements in " + locale);
        }
        int kindCount = 0;
        for (var entry : sounds.entrySet()) {
            if (!entry.getKey().startsWith("entity.mutant_zombie.") && !entry.getKey().startsWith("entity.mutant_skeleton.")) continue;
            kindCount++;
            var arr = entry.getValue().getAsJsonObject().getAsJsonArray("sounds");
            check(arr.size() > 0, "Non-empty sound mapping for " + entry.getKey());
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
        check(json(jar, DATA + "loot_tables/entities/mutant_zombie.json").toString().contains("myriad_calamity:hulk_hammer"), "Zombie death retains its reward");
        check(zombossSoundCount == 16, "Dr. Zomboss has full battle music and 15 SFX entries");
        for (String name : List.of("limb", "pelvis", "rib", "shoulder_pad", "skull")) {
            check(json(jar, DATA + "loot_tables/entities/mutant_skeleton/" + name + ".json").toString().contains("myriad_calamity:mutant_skeleton_" + name),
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

    private static Set<String> registeredItems(JarFile jar) throws IOException, AnalyzerException {
        // Inspect ITEMS.register calls in the shipped class without running Forge's transformed event bus.
        String owner = PACKAGE + "MyriadCalamity";
        var mod = new ClassNode();
        new ClassReader(read(jar, owner + ".class")).accept(mod, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        var initializer = mod.methods.stream().filter(method -> method.name.equals("<clinit>")).findFirst().orElseThrow();
        var frames = new Analyzer<>(new SourceInterpreter()).analyze(owner, initializer);
        var instructions = initializer.instructions.toArray();
        Set<String> items = new LinkedHashSet<>();
        for (int i = 0; i < instructions.length; i++) {
            if (!(instructions[i] instanceof MethodInsnNode call) || !call.owner.equals("net/minecraftforge/registries/DeferredRegister")
                    || !call.name.equals("register") || !call.desc.equals("(Ljava/lang/String;Ljava/util/function/Supplier;)Lnet/minecraftforge/registries/RegistryObject;")) {
                continue;
            }
            var frame = frames[i];
            if (frame == null) continue;
            int receiver = frame.getStackSize() - 3;
            boolean registersItem = frame.getStack(receiver).insns.stream().anyMatch(instruction ->
                instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC
                    && field.owner.equals(owner) && field.name.equals("ITEMS"));
            if (!registersItem) continue;
            for (var source : frame.getStack(receiver + 1).insns) {
                if (!(source instanceof LdcInsnNode literal) || !(literal.cst instanceof String id)) {
                    throw new AssertionError("Could not read an item registry name from the packaged mod class");
                }
                items.add(id);
            }
        }
        return items;
    }

    private static void itemModels(JarFile jar) throws IOException, AnalyzerException {
        var items = registeredItems(jar);
        var eggs = List.of("mutant_zombie_spawn_egg", "mutant_skeleton_spawn_egg", "steve_spawn_egg");
        check(items.containsAll(eggs) && items.containsAll(List.of("debug_projectile_stick", "challenge_letter", "lan_broadcast", "steve_mace", "steve_wind_charge")),
            "The packaged mod registers spawn eggs, challenge items, and Steve's Forge weapons");
        for (String id : items) {
            String model = ASSETS + "models/item/" + id + ".json";
            check(!json(jar, model).keySet().isEmpty(), "Non-empty item model packaged for " + id);
        }
        for (String egg : eggs) {
            String model = ASSETS + "models/item/" + egg + ".json";
            check(json(jar, model).get("parent").getAsString().equals("minecraft:item/template_spawn_egg"),
                "The packaged model for " + egg + " uses the vanilla spawn egg template");
        }
    }

    private static void datapack(JarFile jar) throws IOException {
        var recipe = json(jar, DATA + "recipes/challenge_letter.json");
        var result = recipe.getAsJsonObject("result");
        check(recipe.get("type").getAsString().equals("minecraft:crafting_shapeless") && recipe.getAsJsonArray("ingredients").size() == 4,
            "The challenge letter has a four-ingredient shapeless recipe in the plural recipe directory");
        check(result.get("item").getAsString().equals("myriad_calamity:challenge_letter") && !result.has("id"), "1.20.1 uses result.item");
        check(jar.getEntry(DATA + "recipe/challenge_letter.json") == null, "There is no unused 1.21 recipe path");
        var lanRecipe = json(jar, DATA + "recipes/lan_broadcast.json");
        var lanResult = lanRecipe.getAsJsonObject("result");
        check(lanRecipe.get("type").getAsString().equals("minecraft:crafting_shapeless")
                && lanRecipe.get("category").getAsString().equals("misc")
                && lanRecipe.getAsJsonArray("ingredients").asList().stream()
                    .map(ingredient -> ingredient.getAsJsonObject().get("item").getAsString()).toList()
                    .equals(List.of("minecraft:compass", "minecraft:redstone", "minecraft:copper_ingot")),
            "LAN Broadcast has a shapeless recipe using vanilla survival ingredients");
        check(lanResult.get("item").getAsString().equals("myriad_calamity:lan_broadcast") && lanResult.get("count").getAsInt() == 1
                && !lanResult.has("id") && jar.getEntry(DATA + "recipe/lan_broadcast.json") == null,
            "LAN Broadcast uses the Forge recipe directory and crafts one item using result.item");
        var blocks = json(jar, "data/minecraft/tags/blocks/mineable/pickaxe.json");
        check(blocks.getAsJsonArray("values").toString().contains("myriad_calamity:zomboss_tombstone_base"), "The pickaxe tag is in tags/blocks");
        for (String mob : List.of("zombie", "skeleton")) {
            var tag = json(jar, "data/minecraft/tags/entity_types/" + mob + "s.json");
            check(tag.getAsJsonArray("values").toString().contains("myriad_calamity:mutant_" + mob), "Vanilla mob type tag for " + mob);
        }
        for (String key : List.of("mutant_skeleton_shatter", "mutant_zombie_seismic_wave", "piercing_mob_attack", "player_seismic_wave")) {
            check(json(jar, DATA + "damage_type/" + key + ".json").has("message_id"), "Dynamic damage registry entry " + key);
        }
        var dim = json(jar, DATA + "dimension/zomboss_realm.json");
        var type = json(jar, DATA + "dimension_type/zomboss_realm.json");
        check(dim.get("type").getAsString().equals(type.get("effects").getAsString()) && type.get("ambient_light").getAsFloat() == 1F,
            "The void arena links its custom effect and full ambient light");
    }

    private static void pixelFxPacket() {
        var packet = new PixelFxPacket((byte) 3, (byte) 2, -12.5F, 129F, 7.25F, -.2F, .15F, .3F,
            .75F, 2.5F, 140, 0xFF7E20, true);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.encode(buffer);
            check(PixelFxPacket.decode(buffer).equals(packet) && !buffer.isReadable(), "Pixel-FX packet round-trips all fields");
        } finally {
            buffer.release();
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
        var broadcastModel = json(jar, ASSETS + "models/item/lan_broadcast.json");
        check(broadcastModel.get("parent").getAsString().equals("minecraft:item/generated")
                && broadcastModel.getAsJsonObject("textures").get("layer0").getAsString().equals("myriad_calamity:item/lan_broadcast"),
            "The LAN Broadcast model uses the generated WiFi item texture");
        try (var png = new java.io.ByteArrayInputStream(read(jar, ASSETS + "textures/item/lan_broadcast.png"))) {
            var image = javax.imageio.ImageIO.read(png);
            check(image != null && image.getWidth() == 16 && image.getHeight() == 16, "The packaged LAN Broadcast texture is a 16×16 PNG");
        }
        for (String locale : List.of("en_us", "zh_cn")) {
            var lang = json(jar, ASSETS + "lang/" + locale + ".json");
            for (String key : List.of("entity.myriad_calamity.steve", "boss.myriad_calamity.steve",
                    "item.myriad_calamity.steve_spawn_egg", "entity.myriad_calamity.steve_fishing_hook",
                    "entity.myriad_calamity.steve_pearl")) {
                String translation = lang.get(key).getAsString();
                check(!translation.isBlank() && !translation.contains("?"), "Valid Steve translation " + locale + ": " + key);
            }
            boolean chinese = locale.equals("zh_cn");
            check(lang.get("item.myriad_calamity.lan_broadcast").getAsString().equals(chinese ? "局域网广播" : "LAN Broadcast")
                    && lang.get("tooltip.myriad_calamity.lan_broadcast").getAsString().equals(chinese ? "广播到局域网" : "Broadcast to LAN")
                    && lang.get("tooltip.myriad_calamity.lan_broadcast_hint").getAsString().equals(chinese
                        ? "右键召唤史蒂夫 · PvP宗师加入你的世界。" : "Right-click to summon Steve, PvP Grandmaster into your world."),
                "LAN Broadcast has the exact item name and tooltips in " + locale);
            for (String status : List.of("peaceful", "no_space", "failed")) {
                check(!lang.get("message.myriad_calamity.lan_broadcast_" + status).getAsString().isBlank(),
                    "LAN Broadcast status " + status + " is translated in " + locale);
            }
        }
        for (String item : List.of("steve_mace", "steve_wind_charge")) {
            var model = json(jar, ASSETS + "models/item/" + item + ".json");
            var textures = model.getAsJsonObject("textures");
            check(!textures.keySet().isEmpty(), "Steve weapon has a textured model: " + item);
            for (var value : textures.entrySet()) {
                String texture = value.getValue().getAsString();
                check(texture.startsWith("myriad_calamity:"), "Steve weapon uses its packaged texture: " + item);
                byte[] bytes = read(jar, ASSETS + "textures/" + texture.substring(texture.indexOf(':') + 1) + ".png");
                try (var png = new java.io.ByteArrayInputStream(bytes)) {
                    check(javax.imageio.ImageIO.read(png) != null, "Steve weapon texture decodes: " + item);
                }
            }
            for (String locale : List.of("en_us", "zh_cn")) {
                var lang = json(jar, ASSETS + "lang/" + locale + ".json");
                check(lang.has("item.myriad_calamity." + item), "Translated Steve weapon in " + locale + ": " + item);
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
            itemModels(jar);
            datapack(jar);
        }
        pixelFxPacket();
        models();
        System.out.println("ZombossPortTest: " + checks + " checks passed");
    }
}
