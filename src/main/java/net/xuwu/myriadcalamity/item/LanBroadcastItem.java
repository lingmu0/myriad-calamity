package net.xuwu.myriadcalamity.item;

import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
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
    private static final int COOLDOWN_TICKS = 40;

    public LanBroadcastItem() {
        super(new Properties().stacksTo(16).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator()) return InteractionResultHolder.pass(stack);
        if (!(level instanceof ServerLevel server)) return InteractionResultHolder.success(stack);
        return summon(server, player, stack, ahead(player.position(), player.getYRot(), 6.0))
            ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSpectator()) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos origin = context.getClickedPos().relative(context.getClickedFace());
        return summon(server, player, context.getItemInHand(), origin) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.myriad_calamity.lan_broadcast"));
        lines.add(Component.translatable("tooltip.myriad_calamity.lan_broadcast_hint").withStyle(ChatFormatting.GRAY));
    }

    private boolean summon(ServerLevel level, Player player, ItemStack stack, BlockPos origin) {
        if (player.getCooldowns().isOnCooldown(this)) return false;
        if (!canSummon(level.getDifficulty())) {
            player.displayClientMessage(Component.translatable("message.myriad_calamity.lan_broadcast_peaceful"), true);
            return false;
        }

        EntityType<SteveBoss> type = MyriadCalamity.STEVE.get();
        BlockPos fallback = ahead(player.position(), player.getYRot(), 2.0);
        Optional<BlockPos> spot = findSpawnSpot(origin, fallback, pos -> isSafeSpawn(level, type, pos));
        if (spot.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.myriad_calamity.lan_broadcast_no_space"), true);
            return false;
        }

        SteveBoss steve = type.create(level);
        if (steve != null) {
            Vec3 feet = Vec3.atBottomCenterOf(spot.get());
            Vec3 direction = player.position().subtract(feet);
            float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
            steve.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
            steve.setYHeadRot(yaw);
            steve.setYBodyRot(yaw);
            steve.prepareLanSummon(player);
            if (level.addFreshEntity(steve)) {
                level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.65F, 1.25F);
                level.sendParticles(ParticleTypes.POOF, feet.x, feet.y + 0.45, feet.z, 10, 0.30, 0.20, 0.30, 0.01);
                player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
                if (!player.isCreative()) stack.shrink(1);
                return true;
            }
        }

        player.displayClientMessage(Component.translatable("message.myriad_calamity.lan_broadcast_failed"), true);
        return false;
    }

    static boolean canSummon(Difficulty difficulty) {
        return difficulty != Difficulty.PEACEFUL;
    }

    static BlockPos ahead(Vec3 position, float yaw, double distance) {
        return BlockPos.containing(position.add(Vec3.directionFromRotation(0.0F, yaw).scale(distance)));
    }

    static Optional<BlockPos> findSpawnSpot(BlockPos origin, BlockPos fallback, Predicate<BlockPos> safe) {
        return BlockPos.findClosestMatch(origin, 2, 2, safe)
            .or(() -> BlockPos.findClosestMatch(fallback, 2, 2, safe))
            .map(BlockPos::immutable);
    }

    private static boolean isSafeSpawn(ServerLevel level, EntityType<SteveBoss> type, BlockPos feet) {
        if (!level.isInWorldBounds(feet.below()) || !level.isInWorldBounds(feet.above())
                || !level.hasChunkAt(feet) || !hasSafeBlocks(level, type, feet)) return false;

        AABB bounds = type.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(feet));
        var border = level.getWorldBorder();
        return border.isWithinBounds(bounds.minX, bounds.minZ) && border.isWithinBounds(bounds.maxX, bounds.maxZ)
            && level.noCollision(bounds) && !level.containsAnyLiquid(bounds)
            && level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity.isAlive() && !entity.isSpectator()).isEmpty();
    }

    static boolean hasSafeBlocks(BlockGetter level, EntityType<?> type, BlockPos feet) {
        BlockPos ground = feet.below();
        BlockState support = level.getBlockState(ground);
        return support.isFaceSturdy(level, ground, Direction.UP) && !unsafeBlock(type, support)
            && !unsafeBlock(type, level.getBlockState(feet)) && !unsafeBlock(type, level.getBlockState(feet.above()));
    }

    private static boolean unsafeBlock(EntityType<?> type, BlockState state) {
        return type.isBlockDangerous(state) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.COBWEB);
    }
}
