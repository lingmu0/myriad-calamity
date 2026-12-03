package net.xuwu.myriadcalamity.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** Black clear color and no sky geometry, with full ambient illumination. */
@EventBusSubscriber(modid = MyriadCalamity.ID, value = Dist.CLIENT)
public final class ZombossRealmEffects extends DimensionSpecialEffects {
    public ZombossRealmEffects() { super(Float.NaN, false, SkyType.NONE, true, false); }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return Vec3.ZERO; }
    @Override public boolean isFoggyAt(int x, int z) { return false; }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ZombossArena.ID, new ZombossRealmEffects());
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor event) {
        if (!ZombossArena.inRealm(event.getCamera().getEntity().level()) || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        event.setRed(0);
        event.setGreen(0);
        event.setBlue(0);
    }

    @SubscribeEvent
    public static void fogDistance(ViewportEvent.RenderFog event) {
        if (!ZombossArena.inRealm(event.getCamera().getEntity().level()) || event.getType() != FogType.NONE
                || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) return;
        event.setNearPlaneDistance(56);
        event.setFarPlaneDistance(72);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void footstepCameraShake(ViewportEvent.ComputeCameraAngles event) {
        var level = event.getCamera().getEntity().level();
        if (!ZombossArena.inRealm(level)) return;
        double partial = event.getPartialTick();
        for (Zomboss boss : level.getEntitiesOfClass(Zomboss.class, ZombossArena.ROOM)) {
            double strength = boss.cameraShake(partial);
            if (strength <= .001) continue;
            double phase = (boss.tickCount + partial) * 2.2;
            event.setPitch(event.getPitch() + (float) (Math.cos(phase * 1.3) * strength));
            event.setYaw(event.getYaw() + (float) (Math.sin(phase) * strength * .42));
            event.setRoll(event.getRoll() + (float) (Math.sin(phase * 1.1) * strength * .78));
        }
    }
}
