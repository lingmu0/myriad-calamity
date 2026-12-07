package net.xuwu.myriadcalamity.client;

import java.io.IOException;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.mutant.client.renderer.entity.BodyPartRenderer;
import net.xuwu.myriadcalamity.mutant.client.renderer.entity.MutantArrowRenderer;
import net.xuwu.myriadcalamity.mutant.client.renderer.entity.MutantSkeletonRenderer;
import net.xuwu.myriadcalamity.mutant.client.renderer.entity.MutantZombieRenderer;
import net.xuwu.myriadcalamity.world.ZombossArena;

/**
 * Client registrations that belong to the mod event bus.
 *
 * <p>Forge subscribes an {@code @Mod.EventBusSubscriber} class to exactly one bus, and the
 * annotation defaults to the Forge bus. The runtime client handlers therefore live in
 * {@link ClientEvents} and {@link CloudRealmEffects} on the Forge bus, while everything that
 * has to be registered while the mod loads - entity renderers and the cloud realm's
 * dimension effects - is collected here on the mod bus. Registering these on the Forge bus
 * silently skipped them, which left every custom entity without a renderer.
 */

@Mod.EventBusSubscriber(modid = MyriadCalamity.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModBus {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MyriadCalamity.DANCER.get(),CogworkDancerRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.BLADE.get(),CogworkBladeRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.YANG_JIAN.get(),YangJianRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_HOUND.get(),CelestialHoundRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.TRI_POINTED_BLADE.get(),TriPointedBladeRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.DIVINE_FLYING_SWORD.get(),DivineFlyingSwordRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.LIGHTNING_TRAIL.get(),LightningTrailRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.YANG_JIAN_HAZARD.get(),YangJianHazardRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.DIVINE_DRAGON.get(),DivineDragonRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.DIVINE_DRAGON_PART.get(),net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.SAKURA_WIND_BLADE.get(),SakuraWindBladeRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.DIVINE_THUNDER_HAZARD.get(),DivineThunderHazardRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.SAKURA_RING_WAVE.get(),SakuraRingWaveRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.SAKURA_TORNADO.get(),SakuraTornadoRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.SAKURA_FEATHER_BLADE.get(),SakuraFeatherBladeRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.ZOMBOSS.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.ZOMBOSS_PART.get(), ZombossRenderer.PartRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.DEBUG_PROJECTILE.get(), DebugProjectileRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.ZOMBOSS_RV.get(), ZombossRenderer.ProjectileRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.ZOMBOSS_ELEMENTAL_BALL.get(), ZombossRenderer.ProjectileRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.ZOMBOSS_TOMBSTONE.get(), ZombossRenderer.TombstoneRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.MUTANT_ZOMBIE.get(), MutantZombieRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.MUTANT_SKELETON.get(), MutantSkeletonRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.MUTANT_ARROW.get(), MutantArrowRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.MUTANT_SKELETON_PART.get(), BodyPartRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.STEVE.get(), SteveBossRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.STEVE_HOOK.get(), SteveFishingHookRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.STEVE_PEARL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.STEVE_WIND_CHARGE.get(), SteveWindChargeRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_CHAMPION.get(), CelestialChampionRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_SPIKE.get(), CelestialChampionRenderer.SpikeRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_TRAP.get(), CelestialChampionRenderer.TrapRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_GESTALT.get(), CelestialChampionRenderer.GestaltRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_HAZARD.get(), CelestialChampionRenderer.HazardRenderer::new);
        event.registerEntityRenderer(MyriadCalamity.CELESTIAL_ORB_CORPSE.get(), CelestialChampionRenderer.OrbCorpseRenderer::new);
    }

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new EnlightenedCrownLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        CelestialFlameShader.register(event);
    }

    @SubscribeEvent
    public static void dimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ZombossArena.ID, new ZombossRealmEffects());
        event.register(MyriadCalamity.id("cloud_realm"), new CloudRealmEffects());
        event.register(MyriadCalamity.id("divine_realm"), new DivineRealmEffects());
    }

    private ClientModBus() {}
}
