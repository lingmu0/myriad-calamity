package net.xuwu.myriadcalamity.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import net.xuwu.myriadcalamity.entity.CelestialChampionCombat;
import net.xuwu.myriadcalamity.entity.CelestialGestaltEntity;

/**
 * Enlightened Crown (启迪之冠) — Endgame lunar helmet dropped by Celestial Champion.
 * - Netherite-tier protection + toughness, rendered as 5 floating jade moonglass crystals around the wearer's head.
 * - Passive lunar glow: grants clean flicker-free Night Vision in low light + subtle starlight particles.
 * - Active synergy: when wearer HP >= 75%, melee or ranged attacks summon a mini ally Gestalt (1.5s CD)
 *   dealing 6.0 armor-piercing lunar magic damage!
 */
public final class EnlightenedCrownItem extends ArmorItem {
    public static final String CROWN_NEXT_PROC_TAG = "MyriadEnlightenedCrownNextProc";

    public EnlightenedCrownItem() {
        super(MyriadCalamity.ENLIGHTENED_LUNAR_MATERIAL, Type.HELMET,
            new Properties().stacksTo(1).durability(481).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!(entity instanceof Player player)) return;
        if (player.getItemBySlot(EquipmentSlot.HEAD) != stack) return;

        if (level.isClientSide) {
            if (player.tickCount % 6 == 0) {
                double a = player.tickCount * 0.22;
                level.addParticle(ParticleTypes.GLOW,
                    player.getX() + Math.cos(a) * 0.55,
                    player.getEyeY() + 0.35 + Math.sin(a * 0.5) * 0.08,
                    player.getZ() + Math.sin(a) * 0.55,
                    0, 0.01, 0);
            }
            return;
        }

        // Refresh flicker-free Night Vision in dim light
        if (player.tickCount % 20 == 0) {
            int light = level.getMaxLocalRawBrightness(player.blockPosition());
            if (light < 9) {
                MobEffectInstance existing = player.getEffect(MobEffects.NIGHT_VISION);
                if (existing == null || existing.getDuration() < 240) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 280, 0, true, false, false));
                }
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.myriad_calamity.enlightened_crown.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.myriad_calamity.enlightened_crown.2").withStyle(ChatFormatting.GRAY));
    }

    @EventBusSubscriber(modid = MyriadCalamity.ID)
    public static final class CombatHooks {
        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide || event.getNewDamage() <= 0.0F) return;

            // Direct combat damage wakes targets out of Lunar Drowsiness Trance
            if (!(event.getSource().getDirectEntity() instanceof CelestialGestaltEntity)) {
                LunarDrowsinessEffect.wakeFromDamage(victim);
            }

            // Enlightened Crown Gestalt Ally Proc (avoid recursion from our own ally gestalt; works on BOTH mobs & players!)
            if (event.getSource().getDirectEntity() instanceof CelestialGestaltEntity) return;
            Entity attacker = event.getSource().getEntity();
            if (!(attacker instanceof Player player) || !player.isAlive() || victim == player) return;
            if (!(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof EnlightenedCrownItem)) return;

            long now = player.level().getGameTime();
            long nextReady = player.getPersistentData().getLong(CROWN_NEXT_PROC_TAG);
            if (!CelestialChampionCombat.canCrownProc(player.getHealth(), player.getMaxHealth(), now, nextReady)) return;

            if (victim.level() instanceof ServerLevel sl) {
                player.getPersistentData().putLong(CROWN_NEXT_PROC_TAG, now + CelestialChampionCombat.CROWN_GESTALT_COOLDOWN_TICKS);
                double ang = sl.random.nextDouble() * Math.PI * 2.0;
                double sx = victim.getX() + Math.cos(ang) * 2.6;
                double sz = victim.getZ() + Math.sin(ang) * 2.6;
                double sy = victim.getEyeY() + 0.3;
                Vec3 dir = victim.getEyePosition().subtract(sx, sy, sz).normalize();
                CelestialGestaltEntity ally = CelestialGestaltEntity.create(
                    sl, sx, sy, sz, dir, CelestialGestaltEntity.VARIANT_CROWN_ALLY,
                    player, CelestialChampionCombat.CROWN_GESTALT_DAMAGE);
                ally.setFocusTarget(victim);
                sl.addFreshEntity(ally);
            }
        }
    }
}
