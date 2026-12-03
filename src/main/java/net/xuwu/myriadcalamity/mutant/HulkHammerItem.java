/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1 HulkHammerItem and PlayerEventsHandler, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.mutant.world.level.SeismicWave;

@Mod.EventBusSubscriber(modid = MyriadCalamity.ID)
public final class HulkHammerItem extends Item {
    private record PendingWaves(ServerLevel level, ArrayDeque<SeismicWave> waves) {}
    private static final Map<ServerPlayer, PendingWaves> SEISMIC_WAVES = new WeakHashMap<>();

    public HulkHammerItem(Properties properties) { super(properties); }

    private static final Multimap<Attribute, AttributeModifier> MAIN_HAND = ImmutableMultimap.of(
        Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 8, AttributeModifier.Operation.ADDITION),
        Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.9, AttributeModifier.Operation.ADDITION));

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? MAIN_HAND : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0) {
            stack.hurtAndBreak(2, miner, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    @Override public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity target, LivingEntity attacker) { return true; }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP || context.getPlayer() == null) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer player) {
            ServerLevel level = player.serverLevel();
            Vec3 direction = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 start = player.position().add(direction.scale(1.5)), end = player.position().add(direction.scale(8));
            var wave = new ArrayList<SeismicWave>();
            SeismicWave.createWaves(level, wave, Mth.floor(start.x), Mth.floor(start.z), Mth.floor(end.x), Mth.floor(end.z), Mth.floor(start.y));
            SEISMIC_WAVES.put(player, new PendingWaves(level, new ArrayDeque<>(wave)));
            level.playSound(null, context.getClickedPos(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, .8F, .9F);
            player.getCooldowns().addCooldown(this, 25);
            player.awardStat(Stats.ITEM_USED.get(this));
            context.getItemInHand().hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(context.getHand()));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        PendingWaves pending = SEISMIC_WAVES.get(player);
        if (pending == null) return;
        if (!player.isAlive() || pending.level != player.level()) {
            SEISMIC_WAVES.remove(player);
            return;
        }
        SeismicWave wave = pending.waves.poll();
        if (pending.waves.isEmpty()) SEISMIC_WAVES.remove(player);
        if (wave == null || !MutantCombat.waveInsideRoom(pending.level, wave)) return;
        wave.affectBlocks(pending.level, player);
        for (LivingEntity target : pending.level.getEntitiesOfClass(LivingEntity.class, new AABB(wave.above()),
                e -> e != player && e != player.getVehicle())) {
            target.hurt(MutantCombat.damage(pending.level, MutantRegistry.PLAYER_SEISMIC_WAVE_DAMAGE_TYPE, player), 6 + player.getRandom().nextInt(3));
        }
    }
}
