package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.world.PixelFx.Kind;
import net.xuwu.myriadcalamity.world.PixelFx.Mode;
import net.xuwu.myriadcalamity.world.ZombossArena;

@EventBusSubscriber(modid = MyriadCalamity.ID, value = Dist.CLIENT)
public final class PixelFxClient {
    private static final int MAX_EFFECTS = 512;
    private static final ContextKey<FrameData> PIXEL_FX = new ContextKey<>(MyriadCalamity.id("pixel_fx"));
    private static final ArrayDeque<Effect> EFFECTS = new ArrayDeque<>();
    private static final Vec3 X_AXIS = new Vec3(1, 0, 0);
    private static final Vec3 Y_AXIS = new Vec3(0, 1, 0);
    private static final Vec3 NORTH = new Vec3(0, 0, -1);
    private static ClientLevel level;
    private static long gameTime;

    private record Effect(Kind kind, Mode mode, Vec3 origin, Vec3 motion, float startScale, float endScale,
                          int duration, int rgb, boolean glow, long startTime) {
        float age(long now) { return Math.max(0, now - startTime); }
    }

    private record FrameData(PixelFxView view, boolean clipFloor, float partial, long now,
                             EnumMap<Kind, List<Effect>> byKind) {}

    private PixelFxClient() {}

    public static void spawnLocal(Kind kind, Mode mode, Vec3 pos, Vec3 motion, float startScale, float endScale,
                                  int duration, int rgb, boolean glow) {
        updateLevel(Minecraft.getInstance().level);
        if (level == null || duration <= 0 || !Float.isFinite(startScale) || !Float.isFinite(endScale)
                || startScale < 0 || endScale < 0 || !finite(pos) || !finite(motion)) return;
        if (EFFECTS.size() >= MAX_EFFECTS) EFFECTS.removeFirst();
        EFFECTS.addLast(new Effect(kind, mode, pos, motion, startScale, endScale, duration, rgb, glow, level.getGameTime()));
    }

    public static void tick(Minecraft minecraft) {
        updateLevel(minecraft.level);
        if (level == null) return;
        gameTime = level.getGameTime();
        EFFECTS.removeIf(effect -> effect.age(gameTime) >= effect.duration);
    }

    private static void updateLevel(ClientLevel current) {
        if (level == current) return;
        EFFECTS.clear();
        level = current;
        gameTime = current == null ? 0 : current.getGameTime();
    }

    private static boolean finite(Vec3 vector) {
        return Double.isFinite(vector.x) && Double.isFinite(vector.y) && Double.isFinite(vector.z);
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        updateLevel(event.getLevel());
        if (level == null || EFFECTS.isEmpty()) return;
        long now = level.getGameTime();
        gameTime = now;
        var byKind = new EnumMap<Kind, List<Effect>>(Kind.class);
        for (Effect effect : EFFECTS) {
            byKind.computeIfAbsent(effect.kind, ignored -> new ArrayList<>()).add(effect);
        }
        PixelFxView view = PixelFxView.capture(event.getCamera());
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        event.getRenderState().setRenderData(PIXEL_FX,
            new FrameData(view, ZombossArena.inRealm(level), partial, now, byKind));
    }

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        FrameData frame = event.getLevelRenderState().getRenderData(PIXEL_FX);
        if (frame == null) return;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        for (var group : frame.byKind.entrySet()) {
            RenderType type = RenderTypes.entityTranslucent(group.getKey().texture, false);
            List<Effect> effects = group.getValue();
            collector.submitCustomGeometry(pose, type, (entry, vertices) -> {
                for (Effect effect : effects) draw(vertices, entry, frame, effect, false);
            });
        }
        for (var group : frame.byKind.entrySet()) {
            List<Effect> effects = group.getValue();
            if (effects.stream().anyMatch(Effect::glow)) {
                RenderType type = RenderTypes.eyes(group.getKey().texture);
                collector.submitCustomGeometry(pose, type, (entry, vertices) -> {
                    for (Effect effect : effects) {
                        if (effect.glow) draw(vertices, entry, frame, effect, true);
                    }
                });
            }
        }
    }

    private static void draw(VertexConsumer vertices, PoseStack.Pose pose, FrameData camera, Effect effect, boolean glow) {
        float age = effect.age(camera.now) + camera.partial;
        float progress = Mth.clamp(age / effect.duration, 0F, 1F);
        float scale = Mth.lerp(progress, effect.startScale, effect.endScale);
        if (scale <= 0) return;
        int frames = effect.kind.frames;
        int frame = Math.min(frames - 1, (int) (progress * frames));
        float u0 = frame / (float) frames;
        float u1 = (frame + 1) / (float) frames;
        float alpha = Mth.clamp((1F - progress) * 4F, 0F, 1F);
        int color = color(effect.rgb, glow ? alpha * .30F : alpha, glow);

        if (effect.mode == Mode.GROUND_RING || effect.mode == Mode.EXPANDING_RING) {
            drawGround(vertices, pose, camera, effect.origin, scale * (glow ? 1.02F : 1F), color, u0, u1, glow);
            return;
        }

        Vec3 origin = effect.origin;
        Vec3 right = camera.view.right();
        Vec3 up = camera.view.up();
        if (effect.mode == Mode.WALL_RIFT) {
            Vec3 normal = effect.motion.normalize();
            if (normal.lengthSqr() == 0) return;
            right = (Math.abs(normal.y) > .99 ? NORTH : Y_AXIS).cross(normal).normalize();
            up = normal.cross(right);
            origin = origin.add(normal.scale(.06));
        } else {
            origin = origin.add(effect.motion.scale(age));
        }
        double half = scale * (glow ? .52 : .5);
        quad(vertices, pose, camera, origin, right, up, -half, half, -half, half, color, u0, u1, 0, 1, glow);
    }

    private static void drawGround(VertexConsumer vertices, PoseStack.Pose pose, FrameData camera, Vec3 origin,
                                   double radius, int color, float u0, float u1, boolean glow) {
        double left = -radius, right = radius, south = -radius, north = radius;
        if (camera.clipFloor) {
            left = Math.max(left, ZombossArena.ROOM.minX - origin.x);
            right = Math.min(right, ZombossArena.ROOM.maxX - origin.x);
            south = Math.max(south, origin.z - ZombossArena.ROOM.maxZ);
            north = Math.min(north, origin.z - ZombossArena.ROOM.minZ);
        }
        if (left >= right || south >= north) return;
        // Crop the UVs with the geometry so the visible arc keeps its radius at the walls.
        float leftU = Mth.lerp((float) ((left + radius) / (2 * radius)), u0, u1);
        float rightU = Mth.lerp((float) ((right + radius) / (2 * radius)), u0, u1);
        float northV = (float) ((radius - north) / (2 * radius));
        float southV = (float) ((radius - south) / (2 * radius));
        quad(vertices, pose, camera, origin.add(0, glow ? .085 : .08, 0), X_AXIS, NORTH,
            left, right, south, north, color, leftU, rightU, northV, southV, glow);
    }

    private static void quad(VertexConsumer vertices, PoseStack.Pose pose, FrameData camera, Vec3 origin,
                             Vec3 horizontal, Vec3 vertical, double left, double right, double bottom, double top,
                             int color, float u0, float u1, float v0, float v1, boolean glow) {
        Vec3 center = origin.subtract(camera.view.position());
        Vec3 low = vertical.scale(bottom), high = vertical.scale(top);
        Vec3 west = center.add(horizontal.scale(left)), east = center.add(horizontal.scale(right));
        Vec3 a = west.add(low), b = east.add(low), c = east.add(high), d = west.add(high);
        Vec3 normal = horizontal.cross(vertical);
        vertex(vertices, pose, a, normal, color, u0, v1);
        vertex(vertices, pose, b, normal, color, u1, v1);
        vertex(vertices, pose, c, normal, color, u1, v0);
        vertex(vertices, pose, d, normal, color, u0, v0);
        if (glow) {
            normal = normal.scale(-1);
            vertex(vertices, pose, d, normal, color, u0, v0);
            vertex(vertices, pose, c, normal, color, u1, v0);
            vertex(vertices, pose, b, normal, color, u1, v1);
            vertex(vertices, pose, a, normal, color, u0, v1);
        }
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, Vec3 pos, Vec3 normal, int color, float u, float v) {
        vertices.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
            .setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
            .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    private static int color(int rgb, float alpha, boolean glow) {
        // The eyes render type adds RGB directly, so fade its RGB along with alpha.
        int tint = rgb & 0xFFFFFF;
        if (glow) {
            int red = Math.round((tint >> 16) * alpha);
            int green = Math.round((tint >> 8 & 255) * alpha);
            int blue = Math.round((tint & 255) * alpha);
            tint = red << 16 | green << 8 | blue;
        }
        return Math.round(255 * alpha) << 24 | tint;
    }
}
