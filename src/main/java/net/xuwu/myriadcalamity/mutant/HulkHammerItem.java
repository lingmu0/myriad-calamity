/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Derived from Mutant Monsters 1.21.1 HulkHammerItem and PlayerEventsHandler, commit 15e00d5b8cacfffeafc484a28743897ba03cec13.
 * Copyright (c) the Mutant Monsters authors and contributors (shcott21, Chumbanotz, Fuzs, tdstress).
 * Modified for Myriad Calamity, 2026-12-01. See NOTICE.md and LICENSE.
 */
package net.xuwu.myriadcalamity.mutant;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.mutant.world.level.SeismicWave;

@EventBusSubscriber(modid = MyriadCalamity.ID)
public final class HulkHammerItem extends Item {
    private record PendingWaves(ServerLevel level, ArrayDeque<SeismicWave> waves) {}
    private static final Map<ServerPlayer, PendingWaves> SEISMIC_WAVES = new WeakHashMap<>();

    public HulkHammerItem(Properties properties) { super(properties); }

    public static ItemAttributeModifiers attributes() {
        return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.9, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .build();
    }

    public static Tool tool() { return new Tool(List.of(), 1, 2, true); }

    public static Weapon weapon() { return new Weapon(1, Weapon.AXE_DISABLES_BLOCKING_FOR_SECONDS); }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!stack.has(DataComponents.WEAPON)) {
            stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP || context.getPlayer() == null) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer player) {
            ServerLevel level = player.level();
            Vec3 direction = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 start = player.position().add(direction.scale(1.5)), end = player.position().add(direction.scale(8));
            var wave = new ArrayList<SeismicWave>();
            SeismicWave.createWaves(level, wave, Mth.floor(start.x), Mth.floor(start.z), Mth.floor(end.x), Mth.floor(end.z), Mth.floor(start.y));
            SEISMIC_WAVES.put(player, new PendingWaves(level, new ArrayDeque<>(wave)));
            level.playSound(null, context.getClickedPos(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, .8F, .9F);
            player.getCooldowns().addCooldown(context.getItemInHand(), 25);
            player.awardStat(Stats.ITEM_USED.get(this));
            context.getItemInHand().hurtAndBreak(1, player, context.getHand());
        }
        return context.getLevel().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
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
            target.hurtServer(pending.level, MutantCombat.damage(pending.level, MutantRegistry.PLAYER_SEISMIC_WAVE_DAMAGE_TYPE, player), 6 + player.getRandom().nextInt(3));
        }
    }
}
