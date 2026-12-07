package net.xuwu.myriadcalamity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.xuwu.myriadcalamity.block.DanceAltarBlock;
import net.xuwu.myriadcalamity.block.ZombossTombstoneBlock;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import net.xuwu.myriadcalamity.effect.RoarMarkEffect;
import net.xuwu.myriadcalamity.entity.CelestialChampion;
import net.xuwu.myriadcalamity.entity.CelestialGestaltEntity;
import net.xuwu.myriadcalamity.entity.CelestialHazardEntity;
import net.xuwu.myriadcalamity.entity.CelestialHound;
import net.xuwu.myriadcalamity.entity.CelestialOrbCorpseEntity;
import net.xuwu.myriadcalamity.entity.CelestialSpikeEntity;
import net.xuwu.myriadcalamity.entity.CelestialTrapEntity;
import net.xuwu.myriadcalamity.entity.CogworkBlade;
import net.xuwu.myriadcalamity.entity.CogworkDancer;
import net.xuwu.myriadcalamity.entity.DebugProjectile;
import net.xuwu.myriadcalamity.entity.DivineDragon;
import net.xuwu.myriadcalamity.entity.DivineFlyingSword;
import net.xuwu.myriadcalamity.entity.DivineThunderHazard;
import net.xuwu.myriadcalamity.entity.LightningTrail;
import net.xuwu.myriadcalamity.entity.MutantSkeleton;
import net.xuwu.myriadcalamity.entity.MutantZombie;
import net.xuwu.myriadcalamity.entity.SakuraFeatherBlade;
import net.xuwu.myriadcalamity.entity.SakuraRingWave;
import net.xuwu.myriadcalamity.entity.SakuraTornadoEntity;
import net.xuwu.myriadcalamity.entity.SakuraWindBlade;
import net.xuwu.myriadcalamity.entity.SteveBoss;
import net.xuwu.myriadcalamity.entity.SteveFishingHook;
import net.xuwu.myriadcalamity.entity.StevePearl;
import net.xuwu.myriadcalamity.entity.TriPointedBlade;
import net.xuwu.myriadcalamity.entity.YangJian;
import net.xuwu.myriadcalamity.entity.YangJianHazard;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.entity.ZombossCombat;
import net.xuwu.myriadcalamity.entity.ZombossProjectile;
import net.xuwu.myriadcalamity.entity.ZombossTombstone;
import net.xuwu.myriadcalamity.entity.ZombossTombstoneRules;
import net.xuwu.myriadcalamity.item.CelestialOrbItem;
import net.xuwu.myriadcalamity.item.ChallengeLetterItem;
import net.xuwu.myriadcalamity.item.CloudTalismanItem;
import net.xuwu.myriadcalamity.item.DebugProjectileStickItem;
import net.xuwu.myriadcalamity.item.DivineDragonTearsItem;
import net.xuwu.myriadcalamity.item.EnlightenedCrownItem;
import net.xuwu.myriadcalamity.item.EverblossomBranchItem;
import net.xuwu.myriadcalamity.item.LanBroadcastItem;
import net.xuwu.myriadcalamity.item.WindingKeyItem;
import net.xuwu.myriadcalamity.mutant.HulkHammerItem;
import net.xuwu.myriadcalamity.mutant.MutantRegistry;
import net.xuwu.myriadcalamity.mutant.world.entity.MutantSkeletonBodyPart;
import net.xuwu.myriadcalamity.mutant.world.entity.projectile.MutantArrow;
import net.xuwu.myriadcalamity.network.DebugStickAdjustPayload;
import net.xuwu.myriadcalamity.network.PixelFxPayload;
import net.xuwu.myriadcalamity.world.ModStructures;
import net.xuwu.myriadcalamity.world.PixelFx;

@Mod(MyriadCalamity.ID)
public final class MyriadCalamity {
    public static final String ID = "myriad_calamity";
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<EntityDataSerializer<?>> DATA_SERIALIZERS =
        DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, ID);
    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<CompoundTag>> PLAN_SERIALIZER =
        DATA_SERIALIZERS.register("combat_plan", () -> new EntityDataSerializer<CompoundTag>() {
            @Override public StreamCodec<? super RegistryFriendlyByteBuf, CompoundTag> codec() {
                return ByteBufCodecs.COMPOUND_TAG;
            }
            @Override public CompoundTag copy(CompoundTag value) { return value.copy(); }
        });
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    public static final DeferredHolder<MobEffect, RoarMarkEffect> ROAR_MARK = EFFECTS.register("roar_mark", RoarMarkEffect::new);
    public static final DeferredHolder<MobEffect, LunarDrowsinessEffect> LUNAR_DROWSINESS = EFFECTS.register("lunar_drowsiness", LunarDrowsinessEffect::new);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredBlock<DanceAltarBlock> ALTAR = BLOCKS.registerBlock("dance_altar", DanceAltarBlock::new,
        p -> p.mapColor(MapColor.COLOR_ORANGE).strength(-1, 3600000).sound(SoundType.COPPER).lightLevel(s -> 9).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<ZombossTombstoneBlock> ZOMBOSS_TOMBSTONE_BASE = BLOCKS.registerBlock("zomboss_tombstone_base",
        ZombossTombstoneBlock::new,
        p -> p.mapColor(MapColor.COLOR_GRAY).strength(5, 12).sound(SoundType.STONE).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final DeferredHolder<EntityType<?>, EntityType<CogworkDancer>> DANCER = ENTITIES.register("cogwork_dancer",
        () -> EntityType.Builder.of(CogworkDancer::new, MobCategory.MONSTER).sized(1.25F, 3.5F)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(entityKey("cogwork_dancer")));
    public static final DeferredHolder<EntityType<?>, EntityType<CogworkBlade>> BLADE = ENTITIES.register("cogwork_blade",
        () -> EntityType.Builder.<CogworkBlade>of(CogworkBlade::new, MobCategory.MISC).sized(.6F, .6F)
            .fireImmune().clientTrackingRange(10).updateInterval(1).build(entityKey("cogwork_blade")));
    public static final DeferredHolder<EntityType<?>, EntityType<YangJian>> YANG_JIAN = ENTITIES.register("yang_jian",
        () -> EntityType.Builder.of(YangJian::new, MobCategory.MONSTER).sized(1.4F, 3.6F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("yang_jian")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialHound>> CELESTIAL_HOUND = ENTITIES.register("celestial_hound",
        () -> EntityType.Builder.of(CelestialHound::new, MobCategory.MONSTER).sized(.8F, 1.05F)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(entityKey("celestial_hound")));
    public static final DeferredHolder<EntityType<?>, EntityType<TriPointedBlade>> TRI_POINTED_BLADE = ENTITIES.register("tri_pointed_blade",
        () -> EntityType.Builder.<TriPointedBlade>of(TriPointedBlade::new, MobCategory.MISC).sized(.55F, .55F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("tri_pointed_blade")));
    public static final DeferredHolder<EntityType<?>, EntityType<DivineFlyingSword>> DIVINE_FLYING_SWORD = ENTITIES.register("divine_flying_sword",
        () -> EntityType.Builder.<DivineFlyingSword>of(DivineFlyingSword::new, MobCategory.MISC).sized(.45F, .45F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("divine_flying_sword")));
    public static final DeferredHolder<EntityType<?>, EntityType<LightningTrail>> LIGHTNING_TRAIL = ENTITIES.register("lightning_trail",
        () -> EntityType.Builder.<LightningTrail>of(LightningTrail::new, MobCategory.MISC).sized(.2F, .2F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("lightning_trail")));
    public static final DeferredHolder<EntityType<?>, EntityType<YangJianHazard>> YANG_JIAN_HAZARD = ENTITIES.register("yang_jian_hazard",
        () -> EntityType.Builder.<YangJianHazard>of(YangJianHazard::new, MobCategory.MISC).sized(.2F, .2F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("yang_jian_hazard")));
    public static final DeferredHolder<EntityType<?>, EntityType<DivineDragon>> DIVINE_DRAGON = ENTITIES.register("divine_dragon",
        () -> EntityType.Builder.of(DivineDragon::new, MobCategory.MONSTER).sized(12.0F, 26.0F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(entityKey("divine_dragon")));
    public static final DeferredHolder<EntityType<?>, EntityType<DivineDragon.DragonPart>> DIVINE_DRAGON_PART = ENTITIES.register("divine_dragon_part",
        () -> EntityType.Builder.<DivineDragon.DragonPart>of(DivineDragon.DragonPart::new, MobCategory.MISC)
            .sized(11.0F, 9.5F).fireImmune().noSummon().noSave().clientTrackingRange(24).updateInterval(1)
            .build(entityKey("divine_dragon_part")));
    public static final DeferredHolder<EntityType<?>, EntityType<SakuraWindBlade>> SAKURA_WIND_BLADE = ENTITIES.register("sakura_wind_blade",
        () -> EntityType.Builder.<SakuraWindBlade>of(SakuraWindBlade::new, MobCategory.MISC).sized(1.0F, 1.0F)
            .fireImmune().clientTrackingRange(20).updateInterval(1).build(entityKey("sakura_wind_blade")));
    public static final DeferredHolder<EntityType<?>, EntityType<DivineThunderHazard>> DIVINE_THUNDER_HAZARD = ENTITIES.register("divine_thunder_hazard",
        () -> EntityType.Builder.<DivineThunderHazard>of(DivineThunderHazard::new, MobCategory.MISC).sized(0.4F, 0.4F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(entityKey("divine_thunder_hazard")));
    public static final DeferredHolder<EntityType<?>, EntityType<SakuraRingWave>> SAKURA_RING_WAVE = ENTITIES.register("sakura_ring_wave",
        () -> EntityType.Builder.<SakuraRingWave>of(SakuraRingWave::new, MobCategory.MISC).sized(1.0F, 1.0F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(entityKey("sakura_ring_wave")));
    public static final DeferredHolder<EntityType<?>, EntityType<SakuraTornadoEntity>> SAKURA_TORNADO = ENTITIES.register("sakura_tornado",
        () -> EntityType.Builder.<SakuraTornadoEntity>of(SakuraTornadoEntity::new, MobCategory.MISC).sized(2.0F, 4.0F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(entityKey("sakura_tornado")));
    public static final DeferredHolder<EntityType<?>, EntityType<SakuraFeatherBlade>> SAKURA_FEATHER_BLADE = ENTITIES.register("sakura_feather_blade",
        () -> EntityType.Builder.<SakuraFeatherBlade>of(SakuraFeatherBlade::new, MobCategory.MISC).sized(0.8F, 0.8F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(entityKey("sakura_feather_blade")));
    public static final DeferredHolder<EntityType<?>, EntityType<DebugProjectile>> DEBUG_PROJECTILE = ENTITIES.register("debug_projectile",
        () -> EntityType.Builder.<DebugProjectile>of(DebugProjectile::new, MobCategory.MISC)
            .sized(.15F, .15F).clientTrackingRange(8).updateInterval(2).noSave().build(entityKey("debug_projectile")));
    public static final DeferredHolder<EntityType<?>, EntityType<Zomboss>> ZOMBOSS = ENTITIES.register("zomboss",
        () -> EntityType.Builder.of(Zomboss::new, MobCategory.MONSTER).sized(.5F, .5F)
            .noSave().noSummon().clientTrackingRange(12).build(entityKey("zomboss")));
    public static final DeferredHolder<EntityType<?>, EntityType<Zomboss.Part>> ZOMBOSS_PART = ENTITIES.register("zomboss_part",
        () -> EntityType.Builder.<Zomboss.Part>of(Zomboss.Part::new, MobCategory.MISC).sized(ZombossCombat.LEG_WIDTH, 14)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(entityKey("zomboss_part")));
    public static final DeferredHolder<EntityType<?>, EntityType<ZombossTombstone>> ZOMBOSS_TOMBSTONE = ENTITIES.register("zomboss_tombstone",
        () -> EntityType.Builder.of(ZombossTombstone::new, MobCategory.MISC)
            .sized(ZombossTombstoneRules.MARKER_WIDTH, ZombossTombstoneRules.MARKER_HEIGHT)
            .noSave().noSummon().clientTrackingRange(12).build(entityKey("zomboss_tombstone")));
    public static final DeferredHolder<EntityType<?>, EntityType<ZombossProjectile>> ZOMBOSS_RV = ENTITIES.register("zomboss_rv",
        () -> EntityType.Builder.<ZombossProjectile>of(ZombossProjectile::new, MobCategory.MISC)
            .sized(ZombossProjectile.RV_WIDTH, ZombossProjectile.RV_HEIGHT)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(entityKey("zomboss_rv")));
    public static final DeferredHolder<EntityType<?>, EntityType<ZombossProjectile>> ZOMBOSS_ELEMENTAL_BALL = ENTITIES.register("zomboss_elemental_ball",
        () -> EntityType.Builder.<ZombossProjectile>of(ZombossProjectile::new, MobCategory.MISC)
            .sized(ZombossProjectile.BALL_DIAMETER, ZombossProjectile.BALL_DIAMETER)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(entityKey("zomboss_elemental_ball")));
    public static final DeferredHolder<EntityType<?>, EntityType<MutantZombie>> MUTANT_ZOMBIE = ENTITIES.register("mutant_zombie",
        () -> EntityType.Builder.of(MutantZombie::new, MobCategory.MONSTER).sized(1.8F, 3.2F).eyeHeight(2.8F)
            .clientTrackingRange(10).build(entityKey("mutant_zombie")));
    public static final DeferredHolder<EntityType<?>, EntityType<MutantSkeleton>> MUTANT_SKELETON = ENTITIES.register("mutant_skeleton",
        () -> EntityType.Builder.of(MutantSkeleton::new, MobCategory.MONSTER).sized(1.2F, 3.6F).eyeHeight(3.25F)
            .clientTrackingRange(10).build(entityKey("mutant_skeleton")));
    public static final DeferredHolder<EntityType<?>, EntityType<MutantArrow>> MUTANT_ARROW = ENTITIES.register("mutant_arrow",
        () -> EntityType.Builder.<MutantArrow>of(MutantArrow::new, MobCategory.MISC).noSave().noSummon()
            .clientTrackingRange(8).updateInterval(1).setShouldReceiveVelocityUpdates(false).build(entityKey("mutant_arrow")));
    public static final DeferredHolder<EntityType<?>, EntityType<MutantSkeletonBodyPart>> MUTANT_SKELETON_PART = ENTITIES.register("mutant_skeleton_part",
        () -> EntityType.Builder.<MutantSkeletonBodyPart>of(MutantSkeletonBodyPart::new, MobCategory.MISC)
            .sized(.7F, .7F).clientTrackingRange(8).updateInterval(10).noSummon().build(entityKey("mutant_skeleton_part")));
    public static final DeferredHolder<EntityType<?>, EntityType<SteveBoss>> STEVE = ENTITIES.register("steve",
        () -> EntityType.Builder.of(SteveBoss::new, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F)
            .clientTrackingRange(10).build(entityKey("steve")));
    public static final DeferredHolder<EntityType<?>, EntityType<SteveFishingHook>> STEVE_HOOK = ENTITIES.register("steve_fishing_hook",
        () -> EntityType.Builder.<SteveFishingHook>of(SteveFishingHook::new, MobCategory.MISC).sized(0.25F, 0.25F)
            .noSave().noSummon().clientTrackingRange(10).updateInterval(1).build(entityKey("steve_fishing_hook")));
    public static final DeferredHolder<EntityType<?>, EntityType<StevePearl>> STEVE_PEARL = ENTITIES.register("steve_pearl",
        () -> EntityType.Builder.<StevePearl>of(StevePearl::new, MobCategory.MISC).sized(0.25F, 0.25F)
            .noSave().noSummon().clientTrackingRange(10).updateInterval(1).build(entityKey("steve_pearl")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialChampion>> CELESTIAL_CHAMPION = ENTITIES.register("celestial_champion",
        () -> EntityType.Builder.of(CelestialChampion::new, MobCategory.MONSTER).sized(2.4F, 4.2F).eyeHeight(3.2F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("celestial_champion")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialSpikeEntity>> CELESTIAL_SPIKE = ENTITIES.register("celestial_spike",
        () -> EntityType.Builder.<CelestialSpikeEntity>of(CelestialSpikeEntity::new, MobCategory.MISC).sized(1.15F, 2.3F)
            .fireImmune().clientTrackingRange(12).updateInterval(2).build(entityKey("celestial_spike")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialTrapEntity>> CELESTIAL_TRAP = ENTITIES.register("celestial_trap",
        () -> EntityType.Builder.<CelestialTrapEntity>of(CelestialTrapEntity::new, MobCategory.MISC).sized(0.95F, 1.55F)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(entityKey("celestial_trap")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialGestaltEntity>> CELESTIAL_GESTALT = ENTITIES.register("celestial_gestalt",
        () -> EntityType.Builder.<CelestialGestaltEntity>of(CelestialGestaltEntity::new, MobCategory.MISC).sized(0.85F, 1.15F)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(entityKey("celestial_gestalt")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialHazardEntity>> CELESTIAL_HAZARD = ENTITIES.register("celestial_hazard",
        () -> EntityType.Builder.<CelestialHazardEntity>of(CelestialHazardEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(entityKey("celestial_hazard")));
    public static final DeferredHolder<EntityType<?>, EntityType<CelestialOrbCorpseEntity>> CELESTIAL_ORB_CORPSE = ENTITIES.register("celestial_orb_corpse",
        () -> EntityType.Builder.<CelestialOrbCorpseEntity>of(CelestialOrbCorpseEntity::new, MobCategory.MISC).sized(1.3F, 1.3F)
            .fireImmune().clientTrackingRange(12).updateInterval(2).build(entityKey("celestial_orb_corpse")));

    public static final DeferredHolder<SoundEvent, SoundEvent> DANCER_MUSIC_PHASE1 = music("music.cogwork_dancer_phase1");
    public static final DeferredHolder<SoundEvent, SoundEvent> DANCER_MUSIC_PHASE2 = music("music.cogwork_dancer_phase2");
    public static final DeferredHolder<SoundEvent, SoundEvent> DANCER_MUSIC_PHASE3 = music("music.cogwork_dancer_phase3");
    public static final DeferredHolder<SoundEvent, SoundEvent> DANCER_MUSIC_PHASE4 = music("music.cogwork_dancer_phase4");
    public static final DeferredHolder<SoundEvent, SoundEvent> YANG_JIAN_MUSIC_INTRO = music("music.yang_jian_bgm_intro");
    public static final DeferredHolder<SoundEvent, SoundEvent> YANG_JIAN_MUSIC_MAIN = music("music.yang_jian_bgm_main");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_MUSIC_PHASE1 = music("music.divine_dragon_phase1");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_MUSIC_PHASE2 = music("music.divine_dragon_phase2");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_AMBIENT = music("entity.divine_dragon.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_COIL = music("entity.divine_dragon.coil");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_SWORD_SWING = music("entity.divine_dragon.sword_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_WIND_SLASH = music("entity.divine_dragon.wind_slash");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_GALE_ROAR = music("entity.divine_dragon.gale_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_ATTACK_ROAR = music("entity.divine_dragon.attack_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_THUNDER_ROAR = music("entity.divine_dragon.thunder_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_THUNDER_CHARGE = music("entity.divine_dragon.thunder_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_LIGHTNING_STRIKE = music("entity.divine_dragon.lightning_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_CATACLYSM = music("entity.divine_dragon.cataclysm");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_DEATH_CRY = music("entity.divine_dragon.death_cry");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVINE_DRAGON_HURT = music("entity.divine_dragon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_MUSIC = music("music.zomboss_battle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_STEP = SOUND_EVENTS.register("entity.zomboss.step",
        () -> SoundEvent.createFixedRangeEvent(id("entity.zomboss.step"), 64.0F));
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_STOMP = SOUND_EVENTS.register("entity.zomboss.stomp",
        () -> SoundEvent.createFixedRangeEvent(id("entity.zomboss.stomp"), 64.0F));
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_HEAD_EMERGE = music("entity.zomboss.head_emerge");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_HEAD_RETRACT = music("entity.zomboss.head_retract");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_LAUGH = music("entity.zomboss.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_RV_THROW = music("entity.zomboss.rv_throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_RV_CRASH = music("entity.zomboss.rv_crash");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_FIREBALL = music("entity.zomboss.fireball");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_ICEBALL = music("entity.zomboss.iceball");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_BALL_BOUNCE = music("entity.zomboss.ball_bounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_BALL_COUNTER = music("entity.zomboss.ball_counter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_SUMMON = music("entity.zomboss.summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_TOMBSTONE_RISE = music("entity.zomboss.tombstone");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_HURT = music("entity.zomboss.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMBOSS_DEFEAT = music("entity.zomboss.defeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_MUSIC_P1 = music("music.celestial_champion_phase1");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_MUSIC_P2 = music("music.celestial_champion_phase2");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_MUSIC_P3 = music("music.celestial_champion_phase3");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_FALL_PRE = music("entity.celestial_champion.fall_pre");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_P1_SPAWN = music("entity.celestial_champion.p1_spawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_P2_SPAWN = music("entity.celestial_champion.p2_spawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_P3_SPAWN = music("entity.celestial_champion.p3_spawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_P1_DEATH = music("entity.celestial_champion.p1_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_P2_DEATH = music("entity.celestial_champion.p2_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_P3_DEATH = music("entity.celestial_champion.p3_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SLAM = music("entity.celestial_champion.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_ROLL_BOUNCE = music("entity.celestial_champion.roll_bounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SHIELD = music("entity.celestial_champion.shield");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_STEP = music("entity.celestial_champion.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_CHOP = music("entity.celestial_champion.chop");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SPIKE_PRE = music("entity.celestial_champion.spike_pre");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SPIKE_ERUPT = music("entity.celestial_champion.spike_erupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SPIN = music("entity.celestial_champion.spin");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SUMMON = music("entity.celestial_champion.summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SPELL_CAST = music("entity.celestial_champion.spell_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_STAB = music("entity.celestial_champion.stab");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_BEAM = music("entity.celestial_champion.beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SKYBEAM = music("entity.celestial_champion.skybeam");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_TRAP_PULSE = music("entity.celestial_champion.trap_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> CELESTIAL_SCREAM = music("entity.celestial_champion.scream");

    public static final DeferredItem<Item> CORE = ITEMS.registerSimpleItem("cogwork_heart", p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<WindingKeyItem> KEY = ITEMS.registerItem("winding_key", WindingKeyItem::new,
        p -> p.stacksTo(16).rarity(Rarity.EPIC));
    public static final DeferredItem<SpawnEggItem> EGG = ITEMS.registerItem("cogwork_dancer_spawn_egg", SpawnEggItem::new,
        p -> p.spawnEgg(DANCER.get()));
    public static final DeferredItem<CloudTalismanItem> CLOUD_TALISMAN = ITEMS.registerItem("cloud_talisman", CloudTalismanItem::new,
        p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<Item> DIVINE_SIGIL = ITEMS.registerSimpleItem("divine_sigil", p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<SpawnEggItem> YANG_JIAN_EGG = ITEMS.registerItem("yang_jian_spawn_egg", SpawnEggItem::new,
        p -> p.spawnEgg(YANG_JIAN.get()));
    public static final DeferredItem<EverblossomBranchItem> EVERBLOSSOM_BRANCH =
        ITEMS.registerItem("everblossom_branch", EverblossomBranchItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<DivineDragonTearsItem> DIVINE_DRAGON_TEARS =
        ITEMS.registerItem("divine_dragon_tears", DivineDragonTearsItem::new, p -> p.stacksTo(16).rarity(Rarity.EPIC));
    public static final DeferredItem<SpawnEggItem> DIVINE_DRAGON_EGG =
        ITEMS.registerItem("divine_dragon_spawn_egg", SpawnEggItem::new, p -> p.spawnEgg(DIVINE_DRAGON.get()));
    public static final DeferredItem<SpawnEggItem> MUTANT_ZOMBIE_EGG =
        ITEMS.registerItem("mutant_zombie_spawn_egg", SpawnEggItem::new, p -> p.spawnEgg(MUTANT_ZOMBIE.get()));
    public static final DeferredItem<SpawnEggItem> MUTANT_SKELETON_EGG =
        ITEMS.registerItem("mutant_skeleton_spawn_egg", SpawnEggItem::new, p -> p.spawnEgg(MUTANT_SKELETON.get()));
    public static final DeferredItem<SpawnEggItem> STEVE_SPAWN_EGG =
        ITEMS.registerItem("steve_spawn_egg", SpawnEggItem::new, p -> p.spawnEgg(STEVE.get()));
    public static final DeferredItem<ChallengeLetterItem> CHALLENGE_LETTER =
        ITEMS.registerItem("challenge_letter", ChallengeLetterItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<LanBroadcastItem> LAN_BROADCAST =
        ITEMS.registerItem("lan_broadcast", LanBroadcastItem::new, p -> p.stacksTo(16).rarity(Rarity.EPIC));
    public static final DeferredItem<DebugProjectileStickItem> DEBUG_PROJECTILE_STICK =
        ITEMS.registerItem("debug_projectile_stick", DebugProjectileStickItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> MUTANT_SKELETON_LIMB = ITEMS.registerSimpleItem("mutant_skeleton_limb");
    public static final DeferredItem<Item> MUTANT_SKELETON_PELVIS = ITEMS.registerSimpleItem("mutant_skeleton_pelvis");
    public static final DeferredItem<Item> MUTANT_SKELETON_RIB = ITEMS.registerSimpleItem("mutant_skeleton_rib");
    public static final DeferredItem<Item> MUTANT_SKELETON_SHOULDER_PAD = ITEMS.registerSimpleItem("mutant_skeleton_shoulder_pad");
    public static final DeferredItem<Item> MUTANT_SKELETON_SKULL = ITEMS.registerSimpleItem("mutant_skeleton_skull");
    public static final DeferredItem<HulkHammerItem> HULK_HAMMER = ITEMS.registerItem("hulk_hammer", HulkHammerItem::new,
        p -> p.durability(64).rarity(Rarity.UNCOMMON).attributes(HulkHammerItem.attributes())
            .component(DataComponents.TOOL, HulkHammerItem.tool())
            .component(DataComponents.WEAPON, HulkHammerItem.weapon()));
    public static final DeferredItem<CelestialOrbItem> CELESTIAL_ORB = ITEMS.registerItem("celestial_orb", CelestialOrbItem::new,
        p -> p.stacksTo(16).rarity(Rarity.EPIC));
    public static final DeferredItem<EnlightenedCrownItem> ENLIGHTENED_CROWN = ITEMS.registerItem("enlightened_crown", EnlightenedCrownItem::new);
    public static final DeferredItem<Item> MOONGLASS_SHARD = ITEMS.registerSimpleItem("moonglass_shard", p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> CHARGED_MOONGLASS = ITEMS.registerSimpleItem("charged_moonglass", p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<SpawnEggItem> CELESTIAL_CHAMPION_EGG = ITEMS.registerItem("celestial_champion_spawn_egg", SpawnEggItem::new,
        p -> p.spawnEgg(CELESTIAL_CHAMPION.get()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup." + ID)).icon(() -> KEY.get().getDefaultInstance())
        .displayItems((p, output) -> {
            output.accept(KEY.get()); output.accept(EGG.get()); output.accept(CORE.get());
            output.accept(CLOUD_TALISMAN.get()); output.accept(YANG_JIAN_EGG.get()); output.accept(DIVINE_SIGIL.get());
            output.accept(EVERBLOSSOM_BRANCH.get()); output.accept(DIVINE_DRAGON_EGG.get()); output.accept(DIVINE_DRAGON_TEARS.get());
            output.accept(CHALLENGE_LETTER.get()); output.accept(LAN_BROADCAST.get()); output.accept(DEBUG_PROJECTILE_STICK.get());
            output.accept(MUTANT_ZOMBIE_EGG.get()); output.accept(MUTANT_SKELETON_EGG.get());
            output.accept(STEVE_SPAWN_EGG.get());
            output.accept(CELESTIAL_ORB.get()); output.accept(ENLIGHTENED_CROWN.get());
            output.accept(MOONGLASS_SHARD.get()); output.accept(CHARGED_MOONGLASS.get());
            output.accept(CELESTIAL_CHAMPION_EGG.get());
        }).build());

    public MyriadCalamity(IEventBus bus, ModContainer modContainer) {
        DATA_SERIALIZERS.register(bus);
        ENTITIES.register(bus);
        SOUND_EVENTS.register(bus);
        MutantRegistry.register(bus);
        EFFECTS.register(bus);
        modContainer.registerConfig(ModConfig.Type.COMMON, MyriadConfig.SPEC);
        BLOCKS.register(bus);
        ModStructures.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener(MyriadCalamity::attributes);
        bus.addListener(MyriadCalamity::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
            .playToClient(PixelFxPayload.TYPE, PixelFxPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> PixelFx.handleClient(payload)))
            .playToServer(DebugStickAdjustPayload.TYPE, DebugStickAdjustPayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) DebugProjectileStickItem.cycleSpeed(player);
                }));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(DANCER.get(), CogworkDancer.attributes().build());
        event.put(YANG_JIAN.get(), YangJian.attributes().build());
        event.put(CELESTIAL_HOUND.get(), CelestialHound.attributes().build());
        event.put(DIVINE_DRAGON.get(), DivineDragon.attributes().build());
        event.put(DIVINE_DRAGON_PART.get(), DivineDragon.DragonPart.attributes().build());
        event.put(ZOMBOSS.get(), Zomboss.attributes().build());
        event.put(ZOMBOSS_PART.get(), Zomboss.Part.attributes().build());
        event.put(ZOMBOSS_TOMBSTONE.get(), ZombossTombstone.attributes().build());
        event.put(MUTANT_ZOMBIE.get(), MutantZombie.registerAttributes().build());
        event.put(MUTANT_SKELETON.get(), MutantSkeleton.registerAttributes().build());
        event.put(STEVE.get(), SteveBoss.attributes().build());
        event.put(CELESTIAL_CHAMPION.get(), CelestialChampion.createAttributes().build());
    }

    private static DeferredHolder<SoundEvent, SoundEvent> music(String path) {
        return SOUND_EVENTS.register(path, () -> SoundEvent.createVariableRangeEvent(id(path)));
    }
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(ID, path); }
    private static ResourceKey<EntityType<?>> entityKey(String path) { return ResourceKey.create(Registries.ENTITY_TYPE, id(path)); }
}
