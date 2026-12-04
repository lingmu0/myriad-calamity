package net.xuwu.myriadcalamity.item;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.SteveBoss;

public final class LanBroadcastItem extends Item {
    public LanBroadcastItem(Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos preferred = inFrontOf(player.position(), player.getYRot(), 6);
        return summon(server, player, stack, preferred);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSpectator()) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos preferred = context.getClickedPos().relative(context.getClickedFace());
        return summon(server, player, context.getItemInHand(), preferred);
    }

    private InteractionResult summon(ServerLevel level, Player player, ItemStack stack, BlockPos preferred) {
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!canSummon(level.getDifficulty())) {
            return reportFailure(player, "message.myriad_calamity.lan_broadcast_peaceful");
        }

        EntityType<SteveBoss> type = MyriadCalamity.STEVE.get();
        BlockPos fallback = inFrontOf(player.position(), player.getYRot(), 2);
        var spot = findSpawnSpot(preferred, fallback, pos -> isSafeSpawnSpot(level, type, pos));
        if (spot.isEmpty()) return reportFailure(player, "message.myriad_calamity.lan_broadcast_no_space");

        SteveBoss steve = type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (steve == null) return reportFailure(player, "message.myriad_calamity.lan_broadcast_failed");
        Vec3 spawn = Vec3.atBottomCenterOf(spot.get());
        Vec3 towardPlayer = player.position().subtract(spawn);
        float yaw = (float) Mth.atan2(-towardPlayer.x, towardPlayer.z) * Mth.RAD_TO_DEG;
        steve.snapTo(spawn.x, spawn.y, spawn.z, yaw, 0);
        steve.setYBodyRot(yaw);
        steve.setYHeadRot(yaw);
        steve.prepareLanSummon(player);
        if (!level.addFreshEntity(steve)) return reportFailure(player, "message.myriad_calamity.lan_broadcast_failed");

        level.playSound(null, spot.get(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.65F, 1.25F);
        level.sendParticles(ParticleTypes.POOF, spawn.x, spawn.y + 0.45, spawn.z, 10, 0.30, 0.20, 0.30, 0.01);
        player.getCooldowns().addCooldown(stack, 40);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    static boolean canSummon(Difficulty difficulty) {
        return difficulty != Difficulty.PEACEFUL;
    }

    static BlockPos inFrontOf(Vec3 position, float yaw, int distance) {
        return BlockPos.containing(position.add(Vec3.directionFromRotation(0, yaw).scale(distance)));
    }

    static Optional<BlockPos> findSpawnSpot(BlockPos preferred, BlockPos fallback, Predicate<BlockPos> isSafe) {
        return BlockPos.findClosestMatch(preferred, 2, 2, isSafe)
                .or(() -> BlockPos.findClosestMatch(fallback, 2, 2, isSafe))
                .map(BlockPos::immutable);
    }

    private static boolean isSafeSpawnSpot(ServerLevel level, EntityType<SteveBoss> type, BlockPos feet) {
        BlockPos ground = feet.below();
        BlockPos head = feet.above();
        if (level.isOutsideBuildHeight(ground) || level.isOutsideBuildHeight(head) || !level.hasChunkAt(feet)) {
            return false;
        }
        AABB bounds = type.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(feet));
        var border = level.getWorldBorder();
        return border.isWithinBounds(bounds.minX, bounds.minZ) && border.isWithinBounds(bounds.maxX, bounds.maxZ)
                && hasSafeBlocks(level, type, feet) && level.noCollision(bounds)
                && level.getEntitiesOfClass(LivingEntity.class, bounds, EntitySelector.NO_SPECTATORS).isEmpty();
    }

    static boolean hasSafeBlocks(BlockGetter level, EntityType<?> type, BlockPos feet) {
        BlockPos ground = feet.below();
        BlockState support = level.getBlockState(ground);
        return support.isFaceSturdy(level, ground, Direction.UP) && !support.is(Blocks.MAGMA_BLOCK)
                && !type.isBlockDangerous(support) && isSafeToOccupy(type, level.getBlockState(feet))
                && isSafeToOccupy(type, level.getBlockState(feet.above()));
    }

    private static boolean isSafeToOccupy(EntityType<?> type, BlockState state) {
        return state.getFluidState().isEmpty() && !type.isBlockDangerous(state) && !state.is(Blocks.COBWEB);
    }

    private static InteractionResult reportFailure(Player player, String key) {
        player.sendOverlayMessage(Component.translatable(key));
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.myriad_calamity.lan_broadcast"));
        lines.accept(Component.translatable("tooltip.myriad_calamity.lan_broadcast_hint").withStyle(ChatFormatting.GRAY));
    }
}
