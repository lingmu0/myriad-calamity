package net.xuwu.myriadcalamity.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.xuwu.myriadcalamity.MyriadCalamity;

public final class DebugProjectileStickItem extends Item {
    public static final float MIN_SPEED = 0.25F, MAX_SPEED = 10.0F;
    public static final float MIN_DAMAGE = 1.0F, MAX_DAMAGE = 100_000.0F;

    public DebugProjectileStickItem(Properties properties) { super(properties); }

    private static Settings settings(ItemStack stack) {
        return Settings.read(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
    }

    public static void setSpeed(ItemStack stack, float speed) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> Settings.writeSpeed(tag, speed));
    }

    public static void setDamage(ItemStack stack, float damage) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> Settings.writeDamage(tag, damage));
    }

    public static void cycleSpeed(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (player.isSpectator() || !player.isShiftKeyDown() || !(stack.getItem() instanceof DebugProjectileStickItem)) return;
        setSpeed(stack, settings(stack).nextSpeed());
        showSettings(player, stack);
    }

    public static void showSettings(ServerPlayer player, ItemStack stack) {
        Settings settings = settings(stack);
        player.displayClientMessage(Component.translatable("message.myriad_calamity.debug_projectile_stick.settings",
            stack.getHoverName(), settings.damageText(), Float.toString(settings.speed())), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) activate(serverPlayer, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        return player == null ? InteractionResult.PASS : use(context.getLevel(), player, context.getHand()).getResult();
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return useOn(context);
    }

    private static void activate(ServerPlayer player, ItemStack stack) {
        Settings settings = settings(stack);
        if (player.isShiftKeyDown()) {
            setDamage(stack, settings.nextDamage());
            showSettings(player, stack);
            return;
        }
        var level = player.serverLevel();
        var projectile = MyriadCalamity.DEBUG_PROJECTILE.get().create(level);
        if (projectile == null) return;
        projectile.launch(player, settings.speed(), settings.damage());
        if (level.addFreshEntity(projectile)) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, .8F, 1.42F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Settings settings = settings(stack);
        String key = "tooltip.myriad_calamity.debug_projectile_stick.";
        lines.add(Component.translatable(key + "settings", Float.toString(settings.speed()), settings.damageText()).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(key + "fire").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + "damage").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + "speed").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + "command").withStyle(ChatFormatting.GRAY));
    }

    record Settings(float speed, float damage) {
        private static final float DEFAULT_SPEED = 2.0F, DEFAULT_DAMAGE = 20.0F;
        private static final String SPEED = "DebugSpeed", DAMAGE = "DebugDamage";
        private static final float[] SPEED_PRESETS = {0.5F, 1.0F, 1.5F, 2.0F, 3.0F, 4.0F, 6.0F, 8.0F};
        private static final float[] DAMAGE_PRESETS = {1F, 5F, 10F, 20F, 50F, 100F, 250F, 500F, 1000F, 5000F};

        static Settings read(CompoundTag tag) {
            float speed = tag.contains(SPEED, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(SPEED) : DEFAULT_SPEED;
            float damage = tag.contains(DAMAGE, Tag.TAG_ANY_NUMERIC) ? tag.getFloat(DAMAGE) : DEFAULT_DAMAGE;
            return new Settings(clamp(speed, DEFAULT_SPEED, MIN_SPEED, MAX_SPEED), clamp(damage, DEFAULT_DAMAGE, MIN_DAMAGE, MAX_DAMAGE));
        }

        static void writeSpeed(CompoundTag tag, float speed) {
            tag.putFloat(SPEED, clamp(speed, DEFAULT_SPEED, MIN_SPEED, MAX_SPEED));
        }

        static void writeDamage(CompoundTag tag, float damage) {
            tag.putFloat(DAMAGE, clamp(damage, DEFAULT_DAMAGE, MIN_DAMAGE, MAX_DAMAGE));
        }

        private static float clamp(float value, float fallback, float min, float max) {
            return Float.isNaN(value) ? fallback : Mth.clamp(value, min, max);
        }

        float nextSpeed() { return nextPreset(speed, SPEED_PRESETS); }
        float nextDamage() { return nextPreset(damage, DAMAGE_PRESETS); }

        private static float nextPreset(float current, float[] presets) {
            for (float preset : presets) {
                if (preset > current) return preset;
            }
            return presets[0];
        }

        String damageText() {
            return damage == (int) damage ? Integer.toString((int) damage) : Float.toString(damage);
        }
    }
}
