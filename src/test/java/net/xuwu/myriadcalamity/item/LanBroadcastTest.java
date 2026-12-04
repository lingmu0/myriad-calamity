package net.xuwu.myriadcalamity.item;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.LoadingModList;
import net.xuwu.myriadcalamity.MyriadCalamity;

public final class LanBroadcastTest {
    private static final String ASSETS = "assets/myriad_calamity/";

    public static void run() throws IOException {
        net.xuwu.myriadcalamity.TestFmlBootstrap.init();

        var id = Identifier.parse("myriad_calamity:lan_broadcast");
        check(MyriadCalamity.ITEMS.getEntries().contains(MyriadCalamity.LAN_BROADCAST)
                && MyriadCalamity.LAN_BROADCAST.getId().equals(id), "LAN Broadcast has the expected deferred item registration");
        var registry = (MappedRegistry<Item>) BuiltInRegistries.ITEM;
        // Vanilla bootstrap freezes the registry before any mod objects are added in this standalone test.
        registry.unfreeze(false);
        var components = DataComponentMap.builder().addAll(DataComponents.COMMON_ITEM_COMPONENTS);
        var properties = new Item.Properties() {
            @Override
            public <T> Item.Properties component(DataComponentType<T> type, T value) {
                components.set(type, value);
                return super.component(type, value);
            }
        }.setId(ResourceKey.create(Registries.ITEM, id));
        LanBroadcastItem item = Registry.register(registry, id, new LanBroadcastItem(properties));
        item.builtInRegistryHolder().bindComponents(components.build());
        registry.freeze();
        check(MyriadCalamity.LAN_BROADCAST.get() == item && item.getDefaultInstance().getMaxStackSize() == 16,
                "The deferred item resolves with a maximum stack size of 16");

        var itemDef = json(ASSETS + "items/lan_broadcast.json");
        var itemModel = itemDef.getAsJsonObject("model");
        check(itemModel.get("type").getAsString().equals("minecraft:model")
                && itemModel.get("model").getAsString().equals("myriad_calamity:item/lan_broadcast"),
                "LAN Broadcast item definition points to the item model");
        var model = json(ASSETS + "models/item/lan_broadcast.json");
        check(model.get("parent").getAsString().equals("minecraft:item/generated"), "LAN Broadcast uses a generated item model");
        check(model.getAsJsonObject("textures").get("layer0").getAsString().equals("myriad_calamity:item/lan_broadcast"),
                "The model uses the supplied LAN Broadcast texture");
        try (var input = resource(ASSETS + "textures/item/lan_broadcast.png")) {
            var png = ImageIO.read(input);
            check(png != null && png.getWidth() == 16 && png.getHeight() == 16, "The 16 by 16 icon is available as a PNG");
        }

        translation("en_us", "LAN Broadcast", "Broadcast to LAN", "Right-click to summon Steve, PvP Grandmaster into your world.");
        translation("zh_cn", "局域网广播", "广播到局域网", "右键召唤史蒂夫 · PvP宗师加入你的世界。");
        var tooltip = new ArrayList<Component>();
        item.appendHoverText(item.getDefaultInstance(), Item.TooltipContext.EMPTY, TooltipDisplay.DEFAULT, tooltip::add, TooltipFlag.NORMAL);
        check(tooltip.size() == 2 && tooltip.get(1).getStyle().getColor().equals(TextColor.fromLegacyFormat(ChatFormatting.GRAY)),
                "The secondary tooltip is gray");

        var data = json("data/myriad_calamity/recipe/lan_broadcast.json");
        var ops = RegistryOps.create(JsonOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var recipe = Recipe.CODEC.parse(ops, data).getOrThrow();
        check(recipe instanceof ShapelessRecipe, "Minecraft accepts the LAN Broadcast recipe as shapeless crafting");
        var shapeless = (ShapelessRecipe) recipe;
        var result = shapeless.result();
        check(result != null && result.is(item) && result.count() == 1, "One LAN Broadcast is the recipe output");
        var ingredients = shapeless.placementInfo().ingredients();
        check(ingredients.size() == 3
                && ingredients.stream().anyMatch(i -> i.acceptsItem(Items.COMPASS.builtInRegistryHolder()))
                && ingredients.stream().anyMatch(i -> i.acceptsItem(Items.REDSTONE.builtInRegistryHolder()))
                && ingredients.stream().anyMatch(i -> i.acceptsItem(Items.COPPER_INGOT.builtInRegistryHolder())),
                "A compass, redstone and copper form the survival recipe");

        summonSearch();
        safeBlocks();
    }

    private static void summonSearch() {
        for (Difficulty difficulty : Difficulty.values()) {
            check(LanBroadcastItem.canSummon(difficulty) == (difficulty != Difficulty.PEACEFUL),
                    "Only Peaceful blocks summoning");
        }
        var position = new Vec3(10.5, 64, 20.5);
        BlockPos preferred = LanBroadcastItem.inFrontOf(position, 0, 6);
        BlockPos fallback = LanBroadcastItem.inFrontOf(position, 0, 2);
        check(preferred.equals(new BlockPos(10, 64, 26)), "Air use first searches six blocks ahead");
        check(LanBroadcastItem.inFrontOf(position, 90, 6).equals(new BlockPos(4, 64, 20)), "Search follows the player's yaw");
        check(LanBroadcastItem.findSpawnSpot(preferred, fallback, pos -> true).orElseThrow().equals(preferred),
                "Search starts at the preferred position");
        check(LanBroadcastItem.findSpawnSpot(preferred, fallback, preferred.above()::equals).orElseThrow().equals(preferred.above()),
                "Search can step up to a safe position by the click or air-use origin");
        check(LanBroadcastItem.findSpawnSpot(preferred, fallback, fallback::equals).orElseThrow().equals(fallback),
                "A blocked preferred area falls back to a safe position near the player");
        check(LanBroadcastItem.findSpawnSpot(preferred, fallback, pos -> false).isEmpty(),
                "A fully obstructed search returns no spawn position");
    }

    private static void safeBlocks() {
        var feet = new BlockPos(0, 64, 0);
        var stone = Blocks.STONE.defaultBlockState();
        check(LanBroadcastItem.hasSafeBlocks(new TestBlocks(Map.of(feet.below(), stone)), EntityType.ZOMBIE, feet),
                "A dry clear spot on sturdy ground is safe");
        check(!LanBroadcastItem.hasSafeBlocks(new TestBlocks(Map.of()), EntityType.ZOMBIE, feet), "Air gives no support");
        check(!LanBroadcastItem.hasSafeBlocks(new TestBlocks(Map.of(feet.below(), Blocks.MAGMA_BLOCK.defaultBlockState())),
                EntityType.ZOMBIE, feet), "Magma gives dangerous support");
        for (var unsafe : List.of(Blocks.WATER, Blocks.LAVA, Blocks.COBWEB, Blocks.POWDER_SNOW)) {
            for (var occupied : List.of(feet, feet.above())) {
                var blocks = new TestBlocks(Map.of(feet.below(), stone, occupied, unsafe.defaultBlockState()));
                check(!LanBroadcastItem.hasSafeBlocks(blocks, EntityType.ZOMBIE, feet), "Spawn body space rejects " + unsafe);
            }
        }
    }

    private static void translation(String locale, String name, String description, String hint) throws IOException {
        var lang = json(ASSETS + "lang/" + locale + ".json");
        check(lang.get("item.myriad_calamity.lan_broadcast").getAsString().equals(name), "Localized name for " + locale);
        check(lang.get("tooltip.myriad_calamity.lan_broadcast").getAsString().equals(description), "Exact primary tooltip for " + locale);
        check(lang.get("tooltip.myriad_calamity.lan_broadcast_hint").getAsString().equals(hint), "Exact secondary tooltip for " + locale);
        for (String reason : List.of("peaceful", "no_space", "failed")) {
            check(!lang.get("message.myriad_calamity.lan_broadcast_" + reason).getAsString().isBlank(),
                    "Localized " + reason + " status for " + locale);
        }
    }

    private static JsonObject json(String name) throws IOException {
        try (var reader = new InputStreamReader(resource(name), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static InputStream resource(String name) {
        var stream = LanBroadcastTest.class.getClassLoader().getResourceAsStream(name);
        if (stream == null) throw new AssertionError("Missing resource " + name);
        return stream;
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private record TestBlocks(Map<BlockPos, BlockState> states) implements BlockGetter {
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public BlockState getBlockState(BlockPos pos) { return states.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public int getHeight() { return 384; }
        @Override public int getMinY() { return -64; }
    }
}
