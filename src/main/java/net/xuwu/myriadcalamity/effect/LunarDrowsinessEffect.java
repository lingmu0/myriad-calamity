package net.xuwu.myriadcalamity.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.CelestialChampionCombat;

/**
 * Enlightened Drowsiness ("月眠") — 3D Minecraft adaptation of DST's Gestalt/Trap grogginess.
 * Stacks 1..2 apply mild movement slowdown; reaching 3 stacks triggers a brief 2.0s Trance
 * followed by a 6.0s immunity window, and taking direct combat damage immediately wakes the target.
 */
public final class LunarDrowsinessEffect extends MobEffect {
    public static final String IMMUNE_UNTIL_TAG = "MyriadLunarDrowsyImmuneUntil";
    private static final ResourceLocation SPEED_MOD_ID = MyriadCalamity.id("lunar_drowsiness_slow");

    public LunarDrowsinessEffect() {
        super(MobEffectCategory.HARMFUL, 0x8CE8EB);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, SPEED_MOD_ID, -0.18D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /**
     * Applies one stack of Enlightened Drowsiness to {@code target}.
     * Returns true if the target entered full Trance on this stack.
     */
    public static boolean applyStack(LivingEntity target) {
        if (target == null || !target.isAlive() || target.level().isClientSide) return false;
        long now = target.level().getGameTime();
        long immuneUntil = target.getPersistentData().getLong(IMMUNE_UNTIL_TAG);
        boolean immune = now < immuneUntil;
        MobEffectInstance existing = target.getEffect(MyriadCalamity.LUNAR_DROWSINESS);
        int currentStacks = existing == null ? 0 : existing.getAmplifier() + 1;

        CelestialChampionCombat.DrowsinessResult result = CelestialChampionCombat.nextDrowsinessState(currentStacks, immune);
        if (!result.applied()) return false;

        if (result.triggeredTrance()) {
            target.addEffect(new MobEffectInstance(MyriadCalamity.LUNAR_DROWSINESS, CelestialChampionCombat.TRANCE_TICKS, 2, false, true, true));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, CelestialChampionCombat.TRANCE_TICKS + 20, 0, false, false, false));
            target.getPersistentData().putLong(IMMUNE_UNTIL_TAG, now + CelestialChampionCombat.TRANCE_TICKS + CelestialChampionCombat.TRANCE_IMMUNITY_TICKS);
            if (target.level() instanceof ServerLevel sl) {
                sl.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.1F, 0.65F);
                for (int i = 0; i < 16; i++) {
                    double a = (Math.PI * 2.0 * i) / 16.0;
                    sl.sendParticles(ParticleTypes.GLOW,
                        target.getX() + Math.cos(a) * 1.2, target.getY() + 0.9, target.getZ() + Math.sin(a) * 1.2,
                        1, 0.0, 0.05, 0.0, 0.01);
                }
            }
            return true;
        } else {
            int amp = Math.max(0, result.newStacks() - 1);
            target.addEffect(new MobEffectInstance(MyriadCalamity.LUNAR_DROWSINESS, CelestialChampionCombat.DROWSY_DURATION_TICKS, amp, false, true, true));
            return false;
        }
    }

    /** Direct damage immediately wakes a target out of Enlightened Trance so it never stun-locks. */
    public static void wakeFromDamage(LivingEntity target) {
        if (target == null || target.level().isClientSide) return;
        MobEffectInstance existing = target.getEffect(MyriadCalamity.LUNAR_DROWSINESS);
        if (existing != null && existing.getAmplifier() >= 2) {
            target.removeEffect(MyriadCalamity.LUNAR_DROWSINESS);
            target.removeEffect(MobEffects.CONFUSION);
        }
    }
}
