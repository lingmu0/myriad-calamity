package net.xuwu.myriadcalamity.mutant;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.xuwu.myriadcalamity.MyriadCalamity;

public final class MutantRegistry {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MyriadCalamity.ID);
    public static final ResourceKey<DamageType> PLAYER_SEISMIC_WAVE_DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, MyriadCalamity.id("player_seismic_wave"));
    public static final ResourceKey<DamageType> MUTANT_ZOMBIE_SEISMIC_WAVE_DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, MyriadCalamity.id("mutant_zombie_seismic_wave"));
    public static final ResourceKey<DamageType> MUTANT_SKELETON_SHATTER_DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, MyriadCalamity.id("mutant_skeleton_shatter"));
    public static final ResourceKey<DamageType> PIERCING_MOB_ATTACK_DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, MyriadCalamity.id("piercing_mob_attack"));
    public static final ResourceKey<LootTable> MUTANT_SKELETON_LIMB_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, MyriadCalamity.id("entities/mutant_skeleton/limb"));
    public static final ResourceKey<LootTable> MUTANT_SKELETON_PELVIS_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, MyriadCalamity.id("entities/mutant_skeleton/pelvis"));
    public static final ResourceKey<LootTable> MUTANT_SKELETON_RIB_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, MyriadCalamity.id("entities/mutant_skeleton/rib"));
    public static final ResourceKey<LootTable> MUTANT_SKELETON_SHOULDER_PAD_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, MyriadCalamity.id("entities/mutant_skeleton/shoulder_pad"));
    public static final ResourceKey<LootTable> MUTANT_SKELETON_SKULL_LOOT_TABLE = ResourceKey.create(Registries.LOOT_TABLE, MyriadCalamity.id("entities/mutant_skeleton/skull"));
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_SKELETON_AMBIENT_SOUND_EVENT = sound("entity.mutant_skeleton.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_SKELETON_DEATH_SOUND_EVENT = sound("entity.mutant_skeleton.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_SKELETON_HURT_SOUND_EVENT = sound("entity.mutant_skeleton.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_SKELETON_STEP_SOUND_EVENT = sound("entity.mutant_skeleton.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_ZOMBIE_AMBIENT_SOUND_EVENT = sound("entity.mutant_zombie.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_ZOMBIE_ATTACK_SOUND_EVENT = sound("entity.mutant_zombie.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_ZOMBIE_DEATH_SOUND_EVENT = sound("entity.mutant_zombie.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_ZOMBIE_GRUNT_SOUND_EVENT = sound("entity.mutant_zombie.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_ZOMBIE_HURT_SOUND_EVENT = sound("entity.mutant_zombie.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENTITY_MUTANT_ZOMBIE_ROAR_SOUND_EVENT = sound("entity.mutant_zombie.roar");

    private MutantRegistry() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(MyriadCalamity.id(path)));
    }

    public static void register(IEventBus bus) { SOUNDS.register(bus); }
}
