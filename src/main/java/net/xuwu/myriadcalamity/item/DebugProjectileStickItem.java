package net.xuwu.myriadcalamity.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.xuwu.myriadcalamity.entity.DebugProjectile;

public final class DebugProjectileStickItem extends Item {
    public static final float MIN_SPEED = 0.25F, MAX_SPEED = 10.0F;
    public static final float MIN_DAMAGE = 1.0F, MAX_DAMAGE = 100_000.0F;
    private static final float DEFAULT_SPEED = 2.0F, DEFAULT_DAMAGE = 20.0F;
    private static final String SPEED_TAG = "DebugSpeed", DAMAGE_TAG = "DebugDamage";
    private static final float[] SPEED_PRESETS = {0.5F, 1.0F, 1.5F, 2.0F, 3.0F, 4.0F, 6.0F, 8.0F};
    private static final float[] DAMAGE_PRESETS = {1F, 5F, 10F, 20F, 50F, 100F, 250F, 500F, 1000F, 5000F};
    private static final String STATS_KEY = "tooltip.myriad_calamity.debug_projectile_stick.stats";

    public DebugProjectileStickItem(Properties properties) {
        super(properties);
    }

    public static float speed(ItemStack stack) {
        return Mth.clamp(readValue(stack, SPEED_TAG, DEFAULT_SPEED), MIN_SPEED, MAX_SPEED);
    }

    public static float damage(ItemStack stack) {
        return Mth.clamp(readValue(stack, DAMAGE_TAG, DEFAULT_DAMAGE), MIN_DAMAGE, MAX_DAMAGE);
    }

    private static float readValue(ItemStack stack, String key, float fallback) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains(key, Tag.TAG_ANY_NUMERIC)) return fallback;
        float value = tag.getFloat(key);
        return Float.isNaN(value) ? fallback : value;
    }

    public static void setSpeed(ItemStack stack, float speed) {
        stack.getOrCreateTag().putFloat(SPEED_TAG, Mth.clamp(speed, MIN_SPEED, MAX_SPEED));
    }

    public static void setDamage(ItemStack stack, float damage) {
        stack.getOrCreateTag().putFloat(DAMAGE_TAG, Mth.clamp(damage, MIN_DAMAGE, MAX_DAMAGE));
    }

    public static void cycleSpeed(Player player, ItemStack stack) {
        setSpeed(stack, nextPreset(speed(stack), SPEED_PRESETS));
        showSettings(player, stack);
    }

    private static float nextPreset(float current, float[] presets) {
        for (float preset : presets) {
            if (preset > current) return preset;
        }
        return presets[0];
    }

    public static void showSettings(Player player, ItemStack stack) {
        player.displayClientMessage(Component.translatable(STATS_KEY, speed(stack), damage(stack)), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (player.isShiftKeyDown()) {
                setDamage(stack, nextPreset(damage(stack), DAMAGE_PRESETS));
                showSettings(player, stack);
            } else {
                DebugProjectile.fire(server, player, speed(stack), damage(stack));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(STATS_KEY, speed(stack), damage(stack)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.myriad_calamity.debug_projectile_stick.fire").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.myriad_calamity.debug_projectile_stick.damage").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.myriad_calamity.debug_projectile_stick.speed").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.myriad_calamity.debug_projectile_stick.command").withStyle(ChatFormatting.DARK_GRAY));
    }
}
