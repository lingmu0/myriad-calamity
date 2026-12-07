package net.xuwu.myriadcalamity.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.CelestialChampion;
import net.xuwu.myriadcalamity.world.ZombossArena;

/**
 * Celestial Orb (天体宝珠) — Right-click open ground to call down Celestial Champion in place.
 */
public final class CelestialOrbItem extends Item {
    public CelestialOrbItem(Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        Vec3 forward = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(10.0));
        BlockPos pos = BlockPos.containing(forward.x, player.getY(), forward.z);
        return summonAt(sl, player, stack, pos);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSpectator()) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        return summonAt(sl, player, context.getItemInHand(), pos);
    }

    public static boolean canSummonInDimension(ResourceKey<Level> dimension) {
        return ZombossArena.allowsCelestialOrb(dimension);
    }

    private InteractionResult summonAt(ServerLevel level, Player player, ItemStack stack, BlockPos pos) {
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!canSummonInDimension(level.dimension())) {
            player.sendOverlayMessage(Component.translatable("message.myriad_calamity.celestial_orb_zomboss_arena")
                .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendOverlayMessage(Component.translatable("message.myriad_calamity.celestial_orb_peaceful")
                .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        CelestialChampion boss = MyriadCalamity.CELESTIAL_CHAMPION.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (boss == null) return InteractionResult.FAIL;
        Vec3 spawn = Vec3.atBottomCenterOf(pos);
        Vec3 horizFromPlayer = new Vec3(spawn.x - player.getX(), 0.0D, spawn.z - player.getZ());
        if (horizFromPlayer.lengthSqr() < 6.0D * 6.0D) {
            Vec3 pushDir = horizFromPlayer.lengthSqr() > 1.0E-4
                ? horizFromPlayer.normalize()
                : Vec3.directionFromRotation(0.0F, player.getYRot());
            spawn = new Vec3(player.getX() + pushDir.x * 9.5D, player.getY(), player.getZ() + pushDir.z * 9.5D);
        }
        Vec3 towardPlayer = player.position().subtract(spawn);
        float yaw = (float) Mth.atan2(-towardPlayer.x, towardPlayer.z) * Mth.RAD_TO_DEG;
        boss.snapTo(spawn.x, spawn.y, spawn.z, yaw, 0.0F);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
        boss.beginMeteorSpawn(player.position());
        if (!level.addFreshEntity(boss)) return InteractionResult.FAIL;

        player.getCooldowns().addCooldown(stack, 60);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.myriad_calamity.celestial_orb").withStyle(ChatFormatting.AQUA));
    }
}
