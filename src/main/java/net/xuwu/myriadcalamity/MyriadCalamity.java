package net.xuwu.myriadcalamity;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.xuwu.myriadcalamity.block.DanceAltarBlock;
import net.xuwu.myriadcalamity.world.ModStructures;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.xuwu.myriadcalamity.entity.CogworkDancer;
import net.xuwu.myriadcalamity.entity.DebugProjectile;
import net.xuwu.myriadcalamity.entity.CogworkBlade;
import net.xuwu.myriadcalamity.item.WindingKeyItem;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.minecraft.world.effect.MobEffect;
import net.xuwu.myriadcalamity.effect.LunarDrowsinessEffect;
import net.xuwu.myriadcalamity.effect.RoarMarkEffect;
import net.xuwu.myriadcalamity.entity.CelestialChampion;
import net.xuwu.myriadcalamity.entity.CelestialGestaltEntity;
import net.xuwu.myriadcalamity.entity.CelestialHazardEntity;
import net.xuwu.myriadcalamity.entity.CelestialOrbCorpseEntity;
import net.xuwu.myriadcalamity.entity.CelestialSpikeEntity;
import net.xuwu.myriadcalamity.entity.CelestialTrapEntity;
import net.xuwu.myriadcalamity.item.CelestialOrbItem;
import net.xuwu.myriadcalamity.item.EnlightenedCrownItem;
import net.xuwu.myriadcalamity.entity.YangJian;
import net.xuwu.myriadcalamity.entity.CelestialHound;
import net.xuwu.myriadcalamity.entity.TriPointedBlade;
import net.xuwu.myriadcalamity.entity.DivineFlyingSword;
import net.xuwu.myriadcalamity.entity.LightningTrail;
import net.xuwu.myriadcalamity.entity.YangJianHazard;
import net.xuwu.myriadcalamity.entity.DivineDragon;
import net.xuwu.myriadcalamity.entity.SakuraWindBlade;
import net.xuwu.myriadcalamity.entity.DivineThunderHazard;
import net.xuwu.myriadcalamity.entity.SakuraRingWave;
import net.xuwu.myriadcalamity.entity.SakuraTornadoEntity;
import net.xuwu.myriadcalamity.entity.SakuraFeatherBlade;
import net.xuwu.myriadcalamity.item.CloudTalismanItem;
import net.xuwu.myriadcalamity.item.EverblossomBranchItem;
import net.xuwu.myriadcalamity.item.DivineDragonTearsItem;

import net.xuwu.myriadcalamity.block.ZombossTombstoneBlock;
import net.xuwu.myriadcalamity.entity.MutantZombie;
import net.xuwu.myriadcalamity.entity.MutantSkeleton;
import net.xuwu.myriadcalamity.entity.SteveBoss;
import net.xuwu.myriadcalamity.entity.SteveFishingHook;
import net.xuwu.myriadcalamity.entity.StevePearl;
import net.xuwu.myriadcalamity.entity.SteveWindCharge;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.entity.ZombossCombat;
import net.xuwu.myriadcalamity.entity.ZombossProjectile;
import net.xuwu.myriadcalamity.entity.ZombossTombstone;
import net.xuwu.myriadcalamity.entity.ZombossTombstoneRules;
import net.xuwu.myriadcalamity.item.ChallengeLetterItem;
import net.xuwu.myriadcalamity.item.DebugProjectileStickItem;
import net.xuwu.myriadcalamity.item.LanBroadcastItem;
import net.xuwu.myriadcalamity.mutant.MutantRegistry;
import net.xuwu.myriadcalamity.mutant.HulkHammerItem;
import net.xuwu.myriadcalamity.mutant.world.entity.MutantSkeletonBodyPart;
import net.xuwu.myriadcalamity.mutant.world.entity.projectile.MutantArrow;
import net.xuwu.myriadcalamity.network.PixelFxNetwork;

@Mod(MyriadCalamity.ID)
public final class MyriadCalamity {
    public static final String ID = "myriad_calamity";
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    public static final RegistryObject<RoarMarkEffect> ROAR_MARK = EFFECTS.register("roar_mark", RoarMarkEffect::new);
    public static final RegistryObject<LunarDrowsinessEffect> LUNAR_DROWSINESS = EFFECTS.register("lunar_drowsiness", LunarDrowsinessEffect::new);
    public static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final RegistryObject<DanceAltarBlock> ALTAR=BLOCKS.register("dance_altar",()->new DanceAltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1,3600000).sound(SoundType.COPPER).lightLevel(s->9).pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<ZombossTombstoneBlock> ZOMBOSS_TOMBSTONE_BASE = BLOCKS.register("zomboss_tombstone_base",
        () -> new ZombossTombstoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(5, 12)
            .sound(SoundType.STONE).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final RegistryObject<EntityType<CogworkDancer>> DANCER = ENTITIES.register("cogwork_dancer",
        () -> EntityType.Builder.of(CogworkDancer::new, MobCategory.MONSTER).sized(1.25F, 3.5F)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(ID + ":cogwork_dancer"));
    public static final RegistryObject<EntityType<CogworkBlade>> BLADE=ENTITIES.register("cogwork_blade",
        () -> EntityType.Builder.<CogworkBlade>of(CogworkBlade::new,MobCategory.MISC).sized(.6F,.6F)
            .fireImmune().clientTrackingRange(10).updateInterval(1).build(ID+":cogwork_blade"));
    public static final RegistryObject<SoundEvent> DANCER_MUSIC_PHASE1 = music("music.cogwork_dancer_phase1");
    public static final RegistryObject<EntityType<YangJian>> YANG_JIAN = ENTITIES.register("yang_jian",
        () -> EntityType.Builder.of(YangJian::new, MobCategory.MONSTER).sized(1.4F, 3.6F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(ID + ":yang_jian"));
    public static final RegistryObject<EntityType<CelestialHound>> CELESTIAL_HOUND = ENTITIES.register("celestial_hound",
        () -> EntityType.Builder.of(CelestialHound::new, MobCategory.MONSTER).sized(.8F, 1.05F)
            .fireImmune().clientTrackingRange(12).updateInterval(1).build(ID + ":celestial_hound"));
    public static final RegistryObject<EntityType<TriPointedBlade>> TRI_POINTED_BLADE = ENTITIES.register("tri_pointed_blade",
        () -> EntityType.Builder.<TriPointedBlade>of(TriPointedBlade::new, MobCategory.MISC).sized(.55F, .55F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(ID + ":tri_pointed_blade"));
    public static final RegistryObject<EntityType<DivineFlyingSword>> DIVINE_FLYING_SWORD = ENTITIES.register("divine_flying_sword",
        () -> EntityType.Builder.<DivineFlyingSword>of(DivineFlyingSword::new, MobCategory.MISC).sized(.45F, .45F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(ID + ":divine_flying_sword"));
    public static final RegistryObject<EntityType<LightningTrail>> LIGHTNING_TRAIL = ENTITIES.register("lightning_trail",
        () -> EntityType.Builder.<LightningTrail>of(LightningTrail::new, MobCategory.MISC).sized(.2F, .2F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(ID + ":lightning_trail"));
    public static final RegistryObject<EntityType<YangJianHazard>> YANG_JIAN_HAZARD = ENTITIES.register("yang_jian_hazard",
        () -> EntityType.Builder.<YangJianHazard>of(YangJianHazard::new, MobCategory.MISC).sized(.2F, .2F)
            .fireImmune().clientTrackingRange(16).updateInterval(1).build(ID + ":yang_jian_hazard"));
    public static final RegistryObject<EntityType<DivineDragon>> DIVINE_DRAGON = ENTITIES.register("divine_dragon",
        () -> EntityType.Builder.of(DivineDragon::new, MobCategory.MONSTER).sized(12.0F, 26.0F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(ID + ":divine_dragon"));
    public static final RegistryObject<EntityType<DivineDragon.DragonPart>> DIVINE_DRAGON_PART = ENTITIES.register("divine_dragon_part",
        () -> EntityType.Builder.<DivineDragon.DragonPart>of(DivineDragon.DragonPart::new, MobCategory.MISC)
            .sized(11.0F, 9.5F).fireImmune().noSummon().noSave().clientTrackingRange(24).updateInterval(1)
            .build(ID + ":divine_dragon_part"));
    public static final RegistryObject<EntityType<SakuraWindBlade>> SAKURA_WIND_BLADE = ENTITIES.register("sakura_wind_blade",
        () -> EntityType.Builder.<SakuraWindBlade>of(SakuraWindBlade::new, MobCategory.MISC).sized(1.0F, 1.0F)
            .fireImmune().clientTrackingRange(20).updateInterval(1).build(ID + ":sakura_wind_blade"));
    public static final RegistryObject<EntityType<DivineThunderHazard>> DIVINE_THUNDER_HAZARD = ENTITIES.register("divine_thunder_hazard",
        () -> EntityType.Builder.<DivineThunderHazard>of(DivineThunderHazard::new, MobCategory.MISC).sized(0.4F, 0.4F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(ID + ":divine_thunder_hazard"));
    public static final RegistryObject<EntityType<SakuraRingWave>> SAKURA_RING_WAVE = ENTITIES.register("sakura_ring_wave",
        () -> EntityType.Builder.<SakuraRingWave>of(SakuraRingWave::new, MobCategory.MISC).sized(1.0F, 1.0F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(ID + ":sakura_ring_wave"));
    public static final RegistryObject<EntityType<SakuraTornadoEntity>> SAKURA_TORNADO = ENTITIES.register("sakura_tornado",
        () -> EntityType.Builder.<SakuraTornadoEntity>of(SakuraTornadoEntity::new, MobCategory.MISC).sized(2.0F, 4.0F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(ID + ":sakura_tornado"));
    public static final RegistryObject<EntityType<SakuraFeatherBlade>> SAKURA_FEATHER_BLADE = ENTITIES.register("sakura_feather_blade",
        () -> EntityType.Builder.<SakuraFeatherBlade>of(SakuraFeatherBlade::new, MobCategory.MISC).sized(0.8F, 0.8F)
            .fireImmune().clientTrackingRange(24).updateInterval(1).build(ID + ":sakura_feather_blade"));
    public static final RegistryObject<EntityType<DebugProjectile>> DEBUG_PROJECTILE = ENTITIES.register("debug_projectile",
        () -> EntityType.Builder.of(DebugProjectile::new, MobCategory.MISC).sized(.15F, .15F)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1)
            .setShouldReceiveVelocityUpdates(false).build(ID + ":debug_projectile"));
    public static final RegistryObject<EntityType<Zomboss>> ZOMBOSS = ENTITIES.register("zomboss",
        () -> EntityType.Builder.of(Zomboss::new, MobCategory.MONSTER).sized(.5F, .5F)
            .noSave().noSummon().clientTrackingRange(12).build(ID + ":zomboss"));
    public static final RegistryObject<EntityType<Zomboss.Part>> ZOMBOSS_PART = ENTITIES.register("zomboss_part",
        () -> EntityType.Builder.<Zomboss.Part>of(Zomboss.Part::new, MobCategory.MISC).sized(ZombossCombat.LEG_WIDTH, 14)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(ID + ":zomboss_part"));
    public static final RegistryObject<EntityType<ZombossTombstone>> ZOMBOSS_TOMBSTONE = ENTITIES.register("zomboss_tombstone",
        () -> EntityType.Builder.of(ZombossTombstone::new, MobCategory.MISC)
            .sized(ZombossTombstoneRules.MARKER_WIDTH, ZombossTombstoneRules.MARKER_HEIGHT)
            .noSave().noSummon().clientTrackingRange(12).build(ID + ":zomboss_tombstone"));
    public static final RegistryObject<EntityType<ZombossProjectile>> ZOMBOSS_RV = ENTITIES.register("zomboss_rv",
        () -> EntityType.Builder.<ZombossProjectile>of(ZombossProjectile::new, MobCategory.MISC)
            .sized(ZombossProjectile.RV_WIDTH, ZombossProjectile.RV_HEIGHT)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(ID + ":zomboss_rv"));
    public static final RegistryObject<EntityType<ZombossProjectile>> ZOMBOSS_ELEMENTAL_BALL = ENTITIES.register("zomboss_elemental_ball",
        () -> EntityType.Builder.<ZombossProjectile>of(ZombossProjectile::new, MobCategory.MISC)
            .sized(ZombossProjectile.BALL_DIAMETER, ZombossProjectile.BALL_DIAMETER)
            .noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(ID + ":zomboss_elemental_ball"));
    public static final RegistryObject<EntityType<MutantZombie>> MUTANT_ZOMBIE = ENTITIES.register("mutant_zombie",
        () -> EntityType.Builder.of(MutantZombie::new, MobCategory.MONSTER).sized(1.8F, 3.2F)
            .clientTrackingRange(10).updateInterval(1).build(ID + ":mutant_zombie"));
    public static final RegistryObject<EntityType<MutantSkeleton>> MUTANT_SKELETON = ENTITIES.register("mutant_skeleton",
        () -> EntityType.Builder.of(MutantSkeleton::new, MobCategory.MONSTER).sized(1.2F, 3.6F)
            .clientTrackingRange(10).updateInterval(1).build(ID + ":mutant_skeleton"));
    public static final RegistryObject<EntityType<MutantArrow>> MUTANT_ARROW = ENTITIES.register("mutant_arrow",
        () -> EntityType.Builder.<MutantArrow>of(MutantArrow::new, MobCategory.MISC).noSave().noSummon()
            .clientTrackingRange(8).updateInterval(1).setShouldReceiveVelocityUpdates(false).build(ID + ":mutant_arrow"));
    public static final RegistryObject<EntityType<MutantSkeletonBodyPart>> MUTANT_SKELETON_PART = ENTITIES.register("mutant_skeleton_part",
        () -> EntityType.Builder.<MutantSkeletonBodyPart>of(MutantSkeletonBodyPart::new, MobCategory.MISC)
            .sized(.7F, .7F).clientTrackingRange(8).updateInterval(10).noSummon().build(ID + ":mutant_skeleton_part"));
    public static final RegistryObject<EntityType<SteveBoss>> STEVE = ENTITIES.register("steve",
        () -> EntityType.Builder.of(SteveBoss::new, MobCategory.MONSTER).sized(0.6F, 1.8F)
            .clientTrackingRange(10).build(ID + ":steve"));
    public static final RegistryObject<EntityType<SteveFishingHook>> STEVE_HOOK = ENTITIES.register("steve_fishing_hook",
        () -> EntityType.Builder.<SteveFishingHook>of(SteveFishingHook::new, MobCategory.MISC).sized(0.25F, 0.25F)
            .noSave().noSummon().clientTrackingRange(10).updateInterval(1).build(ID + ":steve_fishing_hook"));
    public static final RegistryObject<EntityType<StevePearl>> STEVE_PEARL = ENTITIES.register("steve_pearl",
        () -> EntityType.Builder.<StevePearl>of(StevePearl::new, MobCategory.MISC).sized(0.25F, 0.25F)
            .noSave().noSummon().clientTrackingRange(10).updateInterval(1).build(ID + ":steve_pearl"));
    public static final RegistryObject<EntityType<SteveWindCharge>> STEVE_WIND_CHARGE = ENTITIES.register("steve_wind_charge",
        () -> EntityType.Builder.<SteveWindCharge>of(SteveWindCharge::new, MobCategory.MISC).sized(0.35F, 0.35F)
            .noSave().noSummon().clientTrackingRange(10).updateInterval(1).build(ID + ":steve_wind_charge"));
    public static final RegistryObject<EntityType<CelestialChampion>> CELESTIAL_CHAMPION = ENTITIES.register("celestial_champion",
        () -> EntityType.Builder.of(CelestialChampion::new, MobCategory.MONSTER).sized(2.4F, 4.2F)
            .fireImmune().clientTrackingRange(20).updateInterval(1).build(ID + ":celestial_champion"));
    public static final RegistryObject<EntityType<CelestialSpikeEntity>> CELESTIAL_SPIKE = ENTITIES.register("celestial_spike",
        () -> EntityType.Builder.<CelestialSpikeEntity>of(CelestialSpikeEntity::new, MobCategory.MISC).sized(1.1F, 2.4F)
            .fireImmune().clientTrackingRange(16).updateInterval(2).build(ID + ":celestial_spike"));
    public static final RegistryObject<EntityType<CelestialTrapEntity>> CELESTIAL_TRAP = ENTITIES.register("celestial_trap",
        () -> EntityType.Builder.<CelestialTrapEntity>of(CelestialTrapEntity::new, MobCategory.MISC).sized(1.0F, 1.8F)
            .fireImmune().clientTrackingRange(20).updateInterval(1).build(ID + ":celestial_trap"));
    public static final RegistryObject<EntityType<CelestialGestaltEntity>> CELESTIAL_GESTALT = ENTITIES.register("celestial_gestalt",
        () -> EntityType.Builder.<CelestialGestaltEntity>of(CelestialGestaltEntity::new, MobCategory.MISC).sized(0.9F, 0.9F)
            .fireImmune().noSave().noSummon().clientTrackingRange(16).updateInterval(1).build(ID + ":celestial_gestalt"));
    public static final RegistryObject<EntityType<CelestialHazardEntity>> CELESTIAL_HAZARD = ENTITIES.register("celestial_hazard",
        () -> EntityType.Builder.<CelestialHazardEntity>of(CelestialHazardEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
            .fireImmune().noSave().noSummon().clientTrackingRange(24).updateInterval(1).build(ID + ":celestial_hazard"));
    public static final RegistryObject<EntityType<CelestialOrbCorpseEntity>> CELESTIAL_ORB_CORPSE = ENTITIES.register("celestial_orb_corpse",
        () -> EntityType.Builder.<CelestialOrbCorpseEntity>of(CelestialOrbCorpseEntity::new, MobCategory.MISC).sized(1.4F, 1.8F)
            .fireImmune().clientTrackingRange(16).updateInterval(2).build(ID + ":celestial_orb_corpse"));
    public static final RegistryObject<SoundEvent> DANCER_MUSIC_PHASE2 = music("music.cogwork_dancer_phase2");
    public static final RegistryObject<SoundEvent> DANCER_MUSIC_PHASE3 = music("music.cogwork_dancer_phase3");
    public static final RegistryObject<SoundEvent> DANCER_MUSIC_PHASE4 = music("music.cogwork_dancer_phase4");
    public static final RegistryObject<SoundEvent> YANG_JIAN_MUSIC_INTRO = music("music.yang_jian_bgm_intro");
    public static final RegistryObject<SoundEvent> YANG_JIAN_MUSIC_MAIN = music("music.yang_jian_bgm_main");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_MUSIC_PHASE1 = music("music.divine_dragon_phase1");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_MUSIC_PHASE2 = music("music.divine_dragon_phase2");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_AMBIENT = music("entity.divine_dragon.ambient");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_COIL = music("entity.divine_dragon.coil");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_SWORD_SWING = music("entity.divine_dragon.sword_swing");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_WIND_SLASH = music("entity.divine_dragon.wind_slash");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_GALE_ROAR = music("entity.divine_dragon.gale_roar");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_ATTACK_ROAR = music("entity.divine_dragon.attack_roar");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_THUNDER_ROAR = music("entity.divine_dragon.thunder_roar");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_THUNDER_CHARGE = music("entity.divine_dragon.thunder_charge");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_LIGHTNING_STRIKE = music("entity.divine_dragon.lightning_strike");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_CATACLYSM = music("entity.divine_dragon.cataclysm");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_DEATH_CRY = music("entity.divine_dragon.death_cry");
    public static final RegistryObject<SoundEvent> DIVINE_DRAGON_HURT = music("entity.divine_dragon.hurt");
    public static final RegistryObject<SoundEvent> ZOMBOSS_MUSIC = music("music.zomboss_battle");
    public static final RegistryObject<SoundEvent> ZOMBOSS_STEP = SOUND_EVENTS.register("entity.zomboss.step",
        () -> SoundEvent.createFixedRangeEvent(id("entity.zomboss.step"), 64.0F));
    public static final RegistryObject<SoundEvent> ZOMBOSS_STOMP = SOUND_EVENTS.register("entity.zomboss.stomp",
        () -> SoundEvent.createFixedRangeEvent(id("entity.zomboss.stomp"), 64.0F));
    public static final RegistryObject<SoundEvent> ZOMBOSS_HEAD_EMERGE = music("entity.zomboss.head_emerge");
    public static final RegistryObject<SoundEvent> ZOMBOSS_HEAD_RETRACT = music("entity.zomboss.head_retract");
    public static final RegistryObject<SoundEvent> ZOMBOSS_LAUGH = music("entity.zomboss.laugh");
    public static final RegistryObject<SoundEvent> ZOMBOSS_RV_THROW = music("entity.zomboss.rv_throw");
    public static final RegistryObject<SoundEvent> ZOMBOSS_RV_CRASH = music("entity.zomboss.rv_crash");
    public static final RegistryObject<SoundEvent> ZOMBOSS_FIREBALL = music("entity.zomboss.fireball");
    public static final RegistryObject<SoundEvent> ZOMBOSS_ICEBALL = music("entity.zomboss.iceball");
    public static final RegistryObject<SoundEvent> ZOMBOSS_BALL_BOUNCE = music("entity.zomboss.ball_bounce");
    public static final RegistryObject<SoundEvent> ZOMBOSS_BALL_COUNTER = music("entity.zomboss.ball_counter");
    public static final RegistryObject<SoundEvent> ZOMBOSS_SUMMON = music("entity.zomboss.summon");
    public static final RegistryObject<SoundEvent> ZOMBOSS_TOMBSTONE_RISE = music("entity.zomboss.tombstone");
    public static final RegistryObject<SoundEvent> ZOMBOSS_HURT = music("entity.zomboss.hurt");
    public static final RegistryObject<SoundEvent> ZOMBOSS_DEFEAT = music("entity.zomboss.defeat");
    public static final RegistryObject<SoundEvent> CELESTIAL_MUSIC_PHASE1 = music("music.celestial_champion_phase1");
    public static final RegistryObject<SoundEvent> CELESTIAL_MUSIC_PHASE2 = music("music.celestial_champion_phase2");
    public static final RegistryObject<SoundEvent> CELESTIAL_MUSIC_PHASE3 = music("music.celestial_champion_phase3");
    public static final RegistryObject<SoundEvent> CELESTIAL_FALL_PRE = music("entity.celestial_champion.fall_pre");
    public static final RegistryObject<SoundEvent> CELESTIAL_P1_SPAWN = music("entity.celestial_champion.p1_spawn");
    public static final RegistryObject<SoundEvent> CELESTIAL_P2_SPAWN = music("entity.celestial_champion.p2_spawn");
    public static final RegistryObject<SoundEvent> CELESTIAL_P3_SPAWN = music("entity.celestial_champion.p3_spawn");
    public static final RegistryObject<SoundEvent> CELESTIAL_P1_DEATH = music("entity.celestial_champion.p1_death");
    public static final RegistryObject<SoundEvent> CELESTIAL_P2_DEATH = music("entity.celestial_champion.p2_death");
    public static final RegistryObject<SoundEvent> CELESTIAL_P3_DEATH = music("entity.celestial_champion.p3_death");
    public static final RegistryObject<SoundEvent> CELESTIAL_SLAM = music("entity.celestial_champion.ground_slam");
    public static final RegistryObject<SoundEvent> CELESTIAL_ROLL_BOUNCE = music("entity.celestial_champion.roll_bounce");
    public static final RegistryObject<SoundEvent> CELESTIAL_SHIELD = music("entity.celestial_champion.shield");
    public static final RegistryObject<SoundEvent> CELESTIAL_STEP = music("entity.celestial_champion.step");
    public static final RegistryObject<SoundEvent> CELESTIAL_CHOP = music("entity.celestial_champion.chop_hit");
    public static final RegistryObject<SoundEvent> CELESTIAL_SPIKE_PRE = music("entity.celestial_champion.spike_pre");
    public static final RegistryObject<SoundEvent> CELESTIAL_SPIKE_ERUPT = music("entity.celestial_champion.spike_erupt");
    public static final RegistryObject<SoundEvent> CELESTIAL_SPIN = music("entity.celestial_champion.spin_attack");
    public static final RegistryObject<SoundEvent> CELESTIAL_SUMMON = music("entity.celestial_champion.summon");
    public static final RegistryObject<SoundEvent> CELESTIAL_SPELL_CAST = music("entity.celestial_champion.spell_cast");
    public static final RegistryObject<SoundEvent> CELESTIAL_STAB = music("entity.celestial_champion.stab");
    public static final RegistryObject<SoundEvent> CELESTIAL_BEAM = music("entity.celestial_champion.beam");
    public static final RegistryObject<SoundEvent> CELESTIAL_SKYBEAM = music("entity.celestial_champion.skybeam");
    public static final RegistryObject<SoundEvent> CELESTIAL_TRAP_PULSE = music("entity.celestial_champion.trap_pulse");
    public static final RegistryObject<SoundEvent> CELESTIAL_SCREAM = music("entity.celestial_champion.scream");
    public static final RegistryObject<Item> CORE = ITEMS.register("cogwork_heart", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<WindingKeyItem> KEY = ITEMS.register("winding_key", () -> new WindingKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final RegistryObject<ForgeSpawnEggItem> EGG = ITEMS.register("cogwork_dancer_spawn_egg",
        () -> new ForgeSpawnEggItem(DANCER, 0x263742, 0xdec68b, new Item.Properties()));
    public static final RegistryObject<CloudTalismanItem> CLOUD_TALISMAN = ITEMS.register("cloud_talisman",
        () -> new CloudTalismanItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> DIVINE_SIGIL = ITEMS.register("divine_sigil", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<ForgeSpawnEggItem> YANG_JIAN_EGG = ITEMS.register("yang_jian_spawn_egg",
        () -> new ForgeSpawnEggItem(YANG_JIAN, 0x202934, 0xc3af7d, new Item.Properties()));
    public static final RegistryObject<EverblossomBranchItem> EVERBLOSSOM_BRANCH = ITEMS.register("everblossom_branch",
        () -> new EverblossomBranchItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<DivineDragonTearsItem> DIVINE_DRAGON_TEARS = ITEMS.register("divine_dragon_tears",
        () -> new DivineDragonTearsItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final RegistryObject<ForgeSpawnEggItem> DIVINE_DRAGON_EGG = ITEMS.register("divine_dragon_spawn_egg",
        () -> new ForgeSpawnEggItem(DIVINE_DRAGON, 0xE6ECEA, 0x72C6A2, new Item.Properties()));
    public static final RegistryObject<ChallengeLetterItem> CHALLENGE_LETTER = ITEMS.register("challenge_letter",
        () -> new ChallengeLetterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<LanBroadcastItem> LAN_BROADCAST = ITEMS.register("lan_broadcast", LanBroadcastItem::new);
    public static final RegistryObject<CelestialOrbItem> CELESTIAL_ORB = ITEMS.register("celestial_orb", CelestialOrbItem::new);
    public static final RegistryObject<EnlightenedCrownItem> ENLIGHTENED_CROWN = ITEMS.register("enlightened_crown", EnlightenedCrownItem::new);
    public static final RegistryObject<Item> MOONGLASS_SHARD = ITEMS.register("moonglass_shard", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CHARGED_MOONGLASS = ITEMS.register("charged_moonglass", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<ForgeSpawnEggItem> CELESTIAL_CHAMPION_EGG = ITEMS.register("celestial_champion_spawn_egg",
        () -> new ForgeSpawnEggItem(CELESTIAL_CHAMPION, 0x4D5B6D, 0x9EC2A8, new Item.Properties()));
    public static final RegistryObject<DebugProjectileStickItem> DEBUG_PROJECTILE_STICK = ITEMS.register("debug_projectile_stick",
        () -> new DebugProjectileStickItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ForgeSpawnEggItem> MUTANT_ZOMBIE_EGG = ITEMS.register("mutant_zombie_spawn_egg",
        () -> new ForgeSpawnEggItem(MUTANT_ZOMBIE, 0x2F4E2E, 0x5C8E46, new Item.Properties()));
    public static final RegistryObject<ForgeSpawnEggItem> MUTANT_SKELETON_EGG = ITEMS.register("mutant_skeleton_spawn_egg",
        () -> new ForgeSpawnEggItem(MUTANT_SKELETON, 0xD8DADC, 0x3BD6E8, new Item.Properties()));
    public static final RegistryObject<ForgeSpawnEggItem> STEVE_SPAWN_EGG = ITEMS.register("steve_spawn_egg",
        () -> new ForgeSpawnEggItem(STEVE, 0x00A7A8, 0x443A3B, new Item.Properties()));
    public static final RegistryObject<AxeItem> STEVE_MACE = ITEMS.register("steve_mace",
        () -> new AxeItem(Tiers.NETHERITE, 5.0F, -3.2F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> STEVE_WIND_CHARGE_ITEM = ITEMS.register("steve_wind_charge",
        () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MUTANT_SKELETON_LIMB = ITEMS.register("mutant_skeleton_limb", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MUTANT_SKELETON_PELVIS = ITEMS.register("mutant_skeleton_pelvis", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MUTANT_SKELETON_RIB = ITEMS.register("mutant_skeleton_rib", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MUTANT_SKELETON_SHOULDER_PAD = ITEMS.register("mutant_skeleton_shoulder_pad", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MUTANT_SKELETON_SKULL = ITEMS.register("mutant_skeleton_skull", () -> new Item(new Item.Properties()));
    public static final RegistryObject<HulkHammerItem> HULK_HAMMER = ITEMS.register("hulk_hammer", () -> new HulkHammerItem(
        new Item.Properties().durability(64).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup." + ID)).icon(() -> KEY.get().getDefaultInstance())
        .displayItems((p, output) -> {
            // 1. Boss 召唤物与战书
            output.accept(KEY.get());
            output.accept(CLOUD_TALISMAN.get());
            output.accept(EVERBLOSSOM_BRANCH.get());
            output.accept(CHALLENGE_LETTER.get());
            output.accept(LAN_BROADCAST.get());
            output.accept(CELESTIAL_ORB.get());

            // 2. Boss 与突变怪物刷怪蛋
            output.accept(EGG.get());
            output.accept(YANG_JIAN_EGG.get());
            output.accept(DIVINE_DRAGON_EGG.get());
            output.accept(STEVE_SPAWN_EGG.get());
            output.accept(CELESTIAL_CHAMPION_EGG.get());
            output.accept(MUTANT_ZOMBIE_EGG.get());
            output.accept(MUTANT_SKELETON_EGG.get());

            // 3. Boss 装备与核心掉落物
            output.accept(ENLIGHTENED_CROWN.get());
            output.accept(CORE.get());
            output.accept(DIVINE_SIGIL.get());
            output.accept(DIVINE_DRAGON_TEARS.get());
            output.accept(MOONGLASS_SHARD.get());
            output.accept(CHARGED_MOONGLASS.get());

            // 4. 突变僵尸与突变骷髅专属装备及骸骨部件
            output.accept(HULK_HAMMER.get());
            output.accept(MUTANT_SKELETON_SKULL.get());
            output.accept(MUTANT_SKELETON_RIB.get());
            output.accept(MUTANT_SKELETON_SHOULDER_PAD.get());
            output.accept(MUTANT_SKELETON_PELVIS.get());
            output.accept(MUTANT_SKELETON_LIMB.get());

            // 5. 调试工具
            output.accept(DEBUG_PROJECTILE_STICK.get());
        }).build());

    // Forge 1.20.1 loads mods through a no-argument constructor and hands out the bus here.
    public MyriadCalamity() {
        PixelFxNetwork.register();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        SOUND_EVENTS.register(bus);
        MutantRegistry.register(bus);
        EFFECTS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MyriadConfig.SPEC);
        BLOCKS.register(bus);
        ModStructures.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener(MyriadCalamity::attributes);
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
    private static RegistryObject<SoundEvent> music(String path) {
        return SOUND_EVENTS.register(path, () -> SoundEvent.createVariableRangeEvent(id(path)));
    }
    public static ResourceLocation id(String path) { return new ResourceLocation(ID, path); }
}
