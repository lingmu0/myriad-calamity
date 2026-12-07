package net.xuwu.myriadcalamity.item;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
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
public final class EnlightenedCrownItem extends Item {
    public static final String CROWN_NEXT_PROC_TAG = "MyriadEnlightenedCrownNextProc";

    public static final ResourceKey<EquipmentAsset> EQUIPMENT_ASSET =
        ResourceKey.create(EquipmentAssets.ROOT_ID, MyriadCalamity.id("enlightened_lunar"));

    public static final ArmorMaterial MATERIAL = new ArmorMaterial(
        45,
        createDefenseMap(),
        22,
        SoundEvents.ARMOR_EQUIP_DIAMOND,
        3.5F,
        0.15F,
        ItemTags.REPAIRS_DIAMOND_ARMOR,
        EQUIPMENT_ASSET
    );

    private static Map<ArmorType, Integer> createDefenseMap() {
        EnumMap<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, 4);
        map.put(ArmorType.LEGGINGS, 7);
        map.put(ArmorType.CHESTPLATE, 9);
        map.put(ArmorType.HELMET, 4);
        map.put(ArmorType.BODY, 11);
        return map;
    }

    public EnlightenedCrownItem(Properties properties) {
        super(properties.humanoidArmor(MATERIAL, ArmorType.HELMET)
            .stacksTo(1)
            .durability(481)
            .rarity(Rarity.EPIC)
            .fireResistant());
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (slot != EquipmentSlot.HEAD || !(entity instanceof Player player)) return;

        if (player.tickCount % 8 == 0) {
            double a = player.tickCount * 0.22;
            level.sendParticles(ParticleTypes.GLOW,
                player.getX() + Math.cos(a) * 0.55,
                player.getEyeY() + 0.35 + Math.sin(a * 0.5) * 0.08,
                player.getZ() + Math.sin(a) * 0.55,
                1, 0.02, 0.02, 0.02, 0.01);
        }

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
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.myriad_calamity.enlightened_crown.1").withStyle(ChatFormatting.AQUA));
        lines.accept(Component.translatable("tooltip.myriad_calamity.enlightened_crown.2").withStyle(ChatFormatting.GRAY));
    }

    @EventBusSubscriber(modid = MyriadCalamity.ID)
    public static final class CombatHooks {
        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide() || event.getInflictedDamage() <= 0.0F) return;

            if (!(event.getSource().getDirectEntity() instanceof CelestialGestaltEntity)) {
                LunarDrowsinessEffect.wakeFromDamage(victim);
            }

            if (event.getSource().getDirectEntity() instanceof CelestialGestaltEntity) return;
            Entity attacker = event.getSource().getEntity();
            if (!(attacker instanceof Player player) || !player.isAlive() || victim == player) return;
            if (!(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof EnlightenedCrownItem)) return;

            long now = player.level().getGameTime();
            long nextReady = player.getPersistentData().getLongOr(CROWN_NEXT_PROC_TAG, 0L);
            if (!CelestialChampionCombat.canCrownProc(player.getHealth(), player.getMaxHealth(), now, nextReady)) return;

            if (victim.level() instanceof ServerLevel sl) {
                player.getPersistentData().putLong(CROWN_NEXT_PROC_TAG, now + CelestialChampionCombat.CROWN_GESTALT_COOLDOWN_TICKS);
                double ang = sl.getRandom().nextDouble() * Math.PI * 2.0;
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
