package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.DivineDragonMath;
import net.xuwu.myriadcalamity.entity.SakuraTornadoEntity;

/** Volumetric UV-scrolling 3D game-VFX wind tornado renderer for Divine Dragon. */
public final class SakuraTornadoRenderer extends EntityRenderer<SakuraTornadoEntity> {
    private static final ResourceLocation WIND_TEX = MyriadCalamity.id("textures/effect/sakura_tornado_wind.png");
    private static final ResourceLocation STREAK_TEX = MyriadCalamity.id("textures/effect/sakura_tornado_streak.png");
    private static final ResourceLocation PETAL_TEX = MyriadCalamity.id("textures/effect/sakura_tornado_petal.png");

    private static final double HEIGHT = DivineDragonMath.TORNADO_HEIGHT;
    private static final double CORE_RADIUS = DivineDragonMath.TORNADO_CORE_RADIUS;
    private static final double UPDRAFT_RADIUS = DivineDragonMath.TORNADO_UPDRAFT_RADIUS;
    private static final double TAU = Math.PI * 2.0;

    private static final int SHELL_BANDS = 28;
    private static final int SHELL_SIDES = 40;
    private static final int COLLAR_COUNT = 12;
    private static final int COLLAR_STEPS = 30;
    private static final int INTAKE_COUNT = 10;
    private static final int INTAKE_STEPS = 22;
    private static final int STREAMLINE_COUNT = 6;
    private static final int STREAMLINE_STEPS = 44;
    private static final int PETAL_COUNT = 64;

    private static final int RGB_CORE_MIST = 0x9EF5D8;
    private static final int RGB_MAIN_WIND = 0x72E4BE;
    private static final int RGB_OUTER_VEIL = 0xB8F3E2;
    private static final int RGB_SKIRT_MIST = 0x89E9C8;
    private static final int RGB_WIND_BRIGHT = 0xDCFFF2;
    private static final int RGB_SAKURA_WIND = 0xFFD0E3;
    private static final int RGB_SAKURA_BRIGHT = 0xFFF0F7;
    private static final int RGB_JADE_RING = 0x62E5BA;
    private static final int RGB_CORE_RING = 0xD8FFF0;

    private static final class Layers extends RenderStateShard {
        static final RenderType WIND_TRANSLUCENT = smoothTranslucent("myriad_sakura_tornado_wind", WIND_TEX);
        static final RenderType STREAK_TRANSLUCENT = smoothTranslucent("myriad_sakura_tornado_streak", STREAK_TEX);
        static final RenderType PETAL_TRANSLUCENT = smoothTranslucent("myriad_sakura_tornado_petal", PETAL_TEX);
        static final RenderType WIND_GLOW = RenderType.eyes(WIND_TEX);
        static final RenderType STREAK_GLOW = RenderType.eyes(STREAK_TEX);

        private Layers() {
            super("myriad_sakura_tornado_layers", () -> {}, () -> {});
        }

        private static RenderType smoothTranslucent(String name, ResourceLocation tex) {
            return RenderType.create(
                name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 2048, false, true,
                RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(tex, true, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
        }
    }

    public SakuraTornadoRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SakuraTornadoEntity tornado, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        ShaderPackSupport.Pass pass = ShaderPackSupport.pass();
        if (pass == ShaderPackSupport.Pass.SHADOW) return;

        double age = tornado.age(partial);
        double life = tornado.lifeProgress(partial);
        double fade = Math.min(1.0, age / 14.0) * Math.min(1.0, (1.0 - life) / 0.12);
        if (fade <= 0.01) return;

        boolean shaders = pass == ShaderPackSupport.Pass.COLOR;
        // Soft sky-lit lightmap keeps shaders lush & natural without neon white blowout.
        int mistLight = shaders ? LightTexture.pack(4, 15) : LightTexture.FULL_BRIGHT;
        PoseStack.Pose entry = pose.last();
        double spin = age * 0.25;

        // Pass 1: Volumetric UV-scrolling translucent wind funnels + sweeping 3D ground vortex skirt
        VertexConsumer windMist = buffers.getBuffer(Layers.WIND_TRANSLUCENT);
        drawFunnelLayer(windMist, entry, mistLight, age, spin, 0.48, 2.0, 2.2,
            age * 0.072, age * 0.044, RGB_CORE_MIST, fade * (shaders ? 0.50 : 0.72), false);
        drawFunnelLayer(windMist, entry, mistLight, age, spin, 0.84, 2.0, 1.8,
            age * 0.048 + 0.35, age * 0.031, RGB_MAIN_WIND, fade * (shaders ? 0.36 : 0.56), false);
        drawFunnelLayer(windMist, entry, mistLight, age, spin, 1.16, 1.0, 1.4,
            age * 0.026 + 0.72, age * 0.018, RGB_OUTER_VEIL, fade * (shaders ? 0.18 : 0.30), false);
        drawGroundSkirt(windMist, entry, mistLight, age, spin, fade * (shaders ? 0.40 : 0.58));

        // Pass 2: Sculpted 3D swirling cyclone wind-bands (collars) + sweeping ground intake gust blades
        VertexConsumer streakMist = buffers.getBuffer(Layers.STREAK_TRANSLUCENT);
        drawCycloneCollars(streakMist, entry, mistLight, age, spin, fade * (shaders ? 0.52 : 0.74), false);
        drawGroundIntakeBlades(streakMist, entry, mistLight, age, spin, fade * (shaders ? 0.48 : 0.68), false);

        // Pass 3: 64 tumbling 3D notched sakura petals swept up the full 42-block cyclone
        VertexConsumer petals = buffers.getBuffer(Layers.PETAL_TRANSLUCENT);
        drawOrbitingPetals(petals, entry, mistLight, age, spin, fade * (shaders ? 0.84 : 0.96));

        // Pass 4: Luminous additive inner wind-filament sheen (shader-safe premultiplied eyes layer)
        VertexConsumer windGlow = buffers.getBuffer(Layers.WIND_GLOW);
        drawFunnelLayer(windGlow, entry, LightTexture.FULL_BRIGHT, age, spin, 0.52, 2.0, 2.4,
            age * 0.085 + 0.18, age * 0.052, RGB_WIND_BRIGHT, fade * (shaders ? 0.22 : 0.36), true);

        // Pass 5: Luminous additive cyclone collar crests, high-speed streamlines, and ground range rings
        VertexConsumer streakGlow = buffers.getBuffer(Layers.STREAK_GLOW);
        drawCycloneCollars(streakGlow, entry, LightTexture.FULL_BRIGHT, age, spin, fade * (shaders ? 0.30 : 0.48), true);
        drawHelicalStreamlines(streakGlow, entry, age, spin, fade * (shaders ? 0.38 : 0.62));
        drawGroundIntakeBlades(streakGlow, entry, LightTexture.FULL_BRIGHT, age, spin, fade * (shaders ? 0.28 : 0.44), true);
        drawGroundRangeRings(streakGlow, entry, spin, fade * (shaders ? 0.45 : 0.72));

        super.render(tornado, yaw, partial, pose, buffers, packedLight);
    }

    /** Classic action-RPG hourglass cyclone silhouette: sweeping base skirt -> taut waist -> blooming crown. */
    private static double funnelRadius(double u) {
        double baseFlare = 4.6 * Math.pow(Math.max(0.0, 1.0 - u / 0.22), 2.2);
        double crownBloom = 2.6 * Math.pow(Math.max(0.0, (u - 0.65) / 0.35), 2.0);
        return 3.4 + 5.6 * Math.pow(u, 0.95) + baseFlare + crownBloom;
    }

    /** Ground-anchored traveling S-curve sway so the 42-block vortex whips organically like living wind. */
    private static Vec3 axisOffset(double u, double age) {
        double amp = 1.65 * Math.pow(u, 1.35);
        double phase = age * 0.105 - u * 4.1;
        return new Vec3(Math.cos(phase) * amp, 0.0, Math.sin(phase) * amp);
    }

    private static double radialWave(double u, double angle, double spin) {
        return 1.0
            + 0.075 * Math.sin(3.0 * angle - u * 10.0 - spin * 1.5)
            + 0.035 * Math.cos(5.0 * angle + u * 14.0 - spin * 2.1);
    }

    private static void drawFunnelLayer(VertexConsumer v, PoseStack.Pose entry, int light, double age, double spin,
                                        double scale, double uRepeat, double vRepeat, double uScroll, double vScroll,
                                        int rgb, double opacity, boolean additive) {
        Vec3[] lower = new Vec3[SHELL_SIDES + 1];
        Vec3[] upper = new Vec3[SHELL_SIDES + 1];
        fillFunnelRing(lower, 0.0, scale, age, spin);
        int lowerColor = packColor(rgb, 0.0, additive);
        float lowerV = (float) vScroll;

        for (int band = 1; band <= SHELL_BANDS; band++) {
            double u = band / (double) SHELL_BANDS;
            fillFunnelRing(upper, u, scale, age, spin);
            // Soft bottom feather + fuller mid-body + graceful top dissolution
            double env = Math.pow(endFade(u), 1.35) * (0.78 + 0.22 * Math.sin(u * Math.PI * 0.85));
            int upperColor = packColor(rgb, opacity * env, additive);
            float upperV = (float) (vScroll - u * vRepeat);

            for (int seg = 0; seg < SHELL_SIDES; seg++) {
                float u0 = (float) (uScroll + (seg / (double) SHELL_SIDES) * uRepeat);
                float u1 = (float) (uScroll + ((seg + 1) / (double) SHELL_SIDES) * uRepeat);
                emitQuad(v, entry, light,
                    lower[seg], lower[seg + 1], upper[seg + 1], upper[seg],
                    u0, lowerV, u1, lowerV, u1, upperV, u0, upperV,
                    lowerColor, lowerColor, upperColor, upperColor, additive);
            }
            Vec3[] tmp = lower;
            lower = upper;
            upper = tmp;
            lowerColor = upperColor;
            lowerV = upperV;
        }
    }

    private static void fillFunnelRing(Vec3[] ring, double u, double scale, double age, double spin) {
        Vec3 axis = axisOffset(u, age);
        double baseR = funnelRadius(u) * scale;
        double y = u * HEIGHT;
        for (int seg = 0; seg <= SHELL_SIDES; seg++) {
            double angle = (seg % SHELL_SIDES) * TAU / SHELL_SIDES;
            double r = baseR * radialWave(u, angle, spin);
            ring[seg] = polar(axis, angle, r, y);
        }
    }

    /** Sweeping 3D curved vortex dust/mist skirt curling off the floor from UPDRAFT_RADIUS into the waist. */
    private static void drawGroundSkirt(VertexConsumer v, PoseStack.Pose entry, int light,
                                        double age, double spin, double opacity) {
        int rings = 10;
        int sides = 36;
        Vec3[] prev = new Vec3[sides + 1];
        Vec3[] curr = new Vec3[sides + 1];
        fillSkirtRing(prev, 0.0, age, spin);
        int prevColor = packColor(RGB_SKIRT_MIST, 0.0, false);
        float prevV = (float) (age * 0.05);

        for (int r = 1; r <= rings; r++) {
            double t = r / (double) rings;
            fillSkirtRing(curr, t, age, spin);
            double env = Math.sin(Math.PI * t);
            int currColor = packColor(RGB_SKIRT_MIST, opacity * env * env, false);
            float currV = (float) (age * 0.05 - t * 1.1);

            for (int seg = 0; seg < sides; seg++) {
                float u0 = (float) (age * 0.042 + (seg / (double) sides) * 2.0);
                float u1 = (float) (age * 0.042 + ((seg + 1) / (double) sides) * 2.0);
                emitQuad(v, entry, light,
                    prev[seg], prev[seg + 1], curr[seg + 1], curr[seg],
                    u0, prevV, u1, prevV, u1, currV, u0, currV,
                    prevColor, prevColor, currColor, currColor, false);
            }
            Vec3[] tmp = prev;
            prev = curr;
            curr = tmp;
            prevColor = currColor;
            prevV = currV;
        }
    }

    private static void fillSkirtRing(Vec3[] ring, double t, double age, double spin) {
        double radius = Mth.lerp(Math.pow(t, 0.82), UPDRAFT_RADIUS + 1.2, CORE_RADIUS * 0.78);
        double y = 0.08 + 5.6 * Math.pow(t, 2.15);
        Vec3 axis = axisOffset(y / HEIGHT, age).scale(t);
        for (int seg = 0; seg <= ring.length - 1; seg++) {
            double angle = (seg % (ring.length - 1)) * TAU / (ring.length - 1);
            double wave = 1.0 + 0.06 * Math.sin(4.0 * angle - spin * 1.8 - t * 4.0);
            ring[seg] = polar(axis, angle, radius * wave, y);
        }
    }

    /** 12 dramatic tilted, rising 3D cyclone wind-slash collars wrapping around the swaying funnel. */
    private static void drawCycloneCollars(VertexConsumer v, PoseStack.Pose entry, int light,
                                           double age, double spin, double opacity, boolean additive) {
        for (int i = 0; i < COLLAR_COUNT; i++) {
            boolean sakura = i % 4 == 3;
            int rgb = sakura ? (additive ? RGB_SAKURA_BRIGHT : RGB_SAKURA_WIND)
                : (additive ? RGB_WIND_BRIGHT : (i % 2 == 0 ? RGB_CORE_MIST : RGB_MAIN_WIND));

            double speed = 0.0085 + (i % 3) * 0.0022;
            double uBase = (i / (double) COLLAR_COUNT + age * speed) % 1.0;
            double lifeEnv = Math.pow(endFade(uBase), 1.1);
            if (lifeEnv <= 0.02) continue;

            double radiusScale = 0.94 + (i % 3) * 0.16;
            double sweep = Math.toRadians(165.0 + (i % 4) * 22.0);
            double direction = sakura ? -1.0 : 1.0;
            double startAngle = i * 2.18 + direction * spin * (1.10 + (i % 3) * 0.14);
            double riseSpan = 0.085 + (i % 3) * 0.018;
            double bandHeight = (2.4 + (i % 4) * 0.55) * (0.75 + 0.45 * uBase);
            double outwardFlare = 0.55 + (i % 3) * 0.25;

            Vec3 prevBot = null;
            Vec3 prevTop = null;
            int prevCol = 0;
            float prevU = 0.0F;

            for (int step = 0; step <= COLLAR_STEPS; step++) {
                double t = step / (double) COLLAR_STEPS;
                double u = Mth.clamp(uBase + (t - 0.5) * riseSpan, 0.01, 0.99);
                double angle = startAngle + direction * sweep * t;
                double r = funnelRadius(u) * radiusScale + outwardFlare * Math.sin(Math.PI * t);
                double halfH = (bandHeight * 0.5) * (0.45 + 0.55 * Math.sin(Math.PI * t));
                double radialTilt = halfH * 0.34;

                Vec3 axis = axisOffset(u, age);
                double y = u * HEIGHT;
                Vec3 bot = polar(axis, angle - direction * 0.06, r - radialTilt, Math.max(0.10, y - halfH));
                Vec3 top = polar(axis, angle + direction * 0.06, r + radialTilt, Math.min(HEIGHT, y + halfH));

                double alpha = opacity * lifeEnv * Math.pow(endFade(t), 0.75) * (sakura ? 0.88 : 1.0);
                int col = packColor(rgb, alpha, additive);
                float texU = (float) t;

                if (prevBot != null) {
                    emitQuad(v, entry, light,
                        prevBot, bot, top, prevTop,
                        prevU, 1.0F, texU, 1.0F, texU, 0.0F, prevU, 0.0F,
                        prevCol, col, col, prevCol, additive);
                }
                prevBot = bot;
                prevTop = top;
                prevCol = col;
                prevU = texU;
            }
        }
    }

    /** 6 fast soaring helical wind-filaments tracing the fastest streamlines up the funnel. */
    private static void drawHelicalStreamlines(VertexConsumer v, PoseStack.Pose entry,
                                               double age, double spin, double opacity) {
        for (int s = 0; s < STREAMLINE_COUNT; s++) {
            boolean sakura = s % 3 == 2;
            int rgb = sakura ? RGB_SAKURA_BRIGHT : RGB_WIND_BRIGHT;
            double dir = sakura ? -1.0 : 1.0;
            double baseAngle = s * TAU / STREAMLINE_COUNT + dir * spin * (1.45 + (s % 2) * 0.25);
            double twist = dir * TAU * (sakura ? 1.45 : 2.15);
            double clearance = sakura ? 0.95 : 0.45 + (s % 2) * 0.35;
            double halfW = sakura ? 0.72 : 0.88;

            Vec3 prevBot = null;
            Vec3 prevTop = null;
            int prevCol = 0;
            float prevU = 0.0F;

            for (int step = 0; step <= STREAMLINE_STEPS; step++) {
                double t = step / (double) STREAMLINE_STEPS;
                double u = 0.02 + 0.95 * t;
                double angle = baseAngle + twist * t + 0.18 * Math.sin(t * TAU + s);
                double r = funnelRadius(u) * radialWave(u, angle, spin) + clearance;
                Vec3 axis = axisOffset(u, age);
                double y = u * HEIGHT;
                double w = halfW * (0.4 + 0.6 * Math.sin(Math.PI * t));
                Vec3 bot = polar(axis, angle, r - w * 0.22, Math.max(0.08, y - w));
                Vec3 top = polar(axis, angle, r + w * 0.22, Math.min(HEIGHT, y + w));

                double pulse = 0.62 + 0.38 * Math.sin(t * TAU * 1.5 - age * 0.32 + s);
                int col = packColor(rgb, opacity * endFade(t) * pulse * (sakura ? 0.85 : 1.0), true);
                float texU = (float) t;

                if (prevBot != null) {
                    emitQuad(v, entry, LightTexture.FULL_BRIGHT,
                        prevBot, bot, top, prevTop,
                        prevU, 1.0F, texU, 1.0F, texU, 0.0F, prevU, 0.0F,
                        prevCol, col, col, prevCol, true);
                }
                prevBot = bot;
                prevTop = top;
                prevCol = col;
                prevU = texU;
            }
        }
    }

    /** 10 sweeping 3D ground-intake wind blades whipping off the cloud floor into the funnel base. */
    private static void drawGroundIntakeBlades(VertexConsumer v, PoseStack.Pose entry, int light,
                                               double age, double spin, double opacity, boolean additive) {
        for (int i = 0; i < INTAKE_COUNT; i++) {
            boolean sakura = i % 3 == 0;
            int rgb = sakura ? (additive ? RGB_SAKURA_BRIGHT : RGB_SAKURA_WIND)
                : (additive ? RGB_WIND_BRIGHT : RGB_CORE_MIST);
            double phase = i * TAU / INTAKE_COUNT + spin * 1.15;

            Vec3 prevIn = null;
            Vec3 prevOut = null;
            int prevCol = 0;
            float prevU = 0.0F;

            for (int step = 0; step <= INTAKE_STEPS; step++) {
                double t = step / (double) INTAKE_STEPS;
                double angle = phase + 2.35 * t * (0.65 + 0.35 * t);
                double r = Mth.lerp(t, UPDRAFT_RADIUS + 0.8, CORE_RADIUS * 0.72);
                double y = 0.14 + 4.8 * t * t * t;
                double w = (1.15 - 0.35 * t) * (0.35 + 0.65 * Math.sin(Math.PI * t));
                Vec3 axis = axisOffset(y / HEIGHT, age).scale(t);

                // Tilt gradually from flat horizontal on the floor to upright vertical as it joins the funnel!
                double lift = t * t;
                Vec3 inPt = polar(axis, angle, r - w * (1.0 - 0.65 * lift), y + w * 0.75 * lift);
                Vec3 outPt = polar(axis, angle, r + w * (1.0 - 0.65 * lift), Math.max(0.06, y - w * 0.45 * lift));

                int col = packColor(rgb, opacity * endFade(t) * (sakura ? 0.85 : 1.0), additive);
                float texU = (float) t;

                if (prevIn != null) {
                    emitQuad(v, entry, light,
                        prevIn, inPt, outPt, prevOut,
                        prevU, 0.0F, texU, 0.0F, texU, 1.0F, prevU, 1.0F,
                        prevCol, col, col, prevCol, additive);
                }
                prevIn = inPt;
                prevOut = outPt;
                prevCol = col;
                prevU = texU;
            }
        }
    }

    /** Sleek glowing ground wind rings marking the benign outer updraft (10.2) and damaging inner core (5.0). */
    private static void drawGroundRangeRings(VertexConsumer v, PoseStack.Pose entry, double spin, double opacity) {
        drawWindRing(v, entry, UPDRAFT_RADIUS, 0.14, 0.85, spin * 0.45, RGB_JADE_RING, opacity * 0.62);
        drawWindRing(v, entry, CORE_RADIUS, 0.24, 0.72, -spin * 0.95, RGB_CORE_RING, opacity * 0.95);
    }

    private static void drawWindRing(VertexConsumer v, PoseStack.Pose entry, double radius, double y,
                                     double halfWidth, double phase, int rgb, double opacity) {
        int segs = 48;
        int col = packColor(rgb, opacity, true);
        for (int i = 0; i < segs; i++) {
            double a0 = phase + i * TAU / segs;
            double a1 = phase + (i + 1) * TAU / segs;
            Vec3 in0 = polar(Vec3.ZERO, a0, radius - halfWidth, y);
            Vec3 in1 = polar(Vec3.ZERO, a1, radius - halfWidth, y);
            Vec3 out1 = polar(Vec3.ZERO, a1, radius + halfWidth, y);
            Vec3 out0 = polar(Vec3.ZERO, a0, radius + halfWidth, y);
            // Map 4 wind-slash arcs seamlessly around the circle
            float u0 = (float) ((i % 12) / 12.0);
            float u1 = (float) (((i % 12) + 1) / 12.0);
            emitQuad(v, entry, LightTexture.FULL_BRIGHT,
                in0, in1, out1, out0,
                u0, 0.0F, u1, 0.0F, u1, 1.0F, u0, 1.0F,
                col, col, col, col, true);
        }
    }

    /** 64 tumbling 3D notched sakura petals carried violently up and around the swaying 42-block cyclone. */
    private static void drawOrbitingPetals(VertexConsumer v, PoseStack.Pose entry, int light,
                                           double age, double spin, double opacity) {
        for (int i = 0; i < PETAL_COUNT; i++) {
            double speed = 0.011 + (i % 4) * 0.0022;
            double u = (i / (double) PETAL_COUNT + age * speed) % 1.0;
            double env = endFade(u);
            if (env <= 0.02) continue;

            double angle = i * 2.39996 + spin * (1.08 + (i % 5) * 0.14) + u * 8.5;
            double r = funnelRadius(u) * radialWave(u, angle, spin) + 0.55 + (i % 6) * 0.42;
            Vec3 center = polar(axisOffset(u, age), angle, r, u * HEIGHT);

            double size = (0.34 + (i % 5) * 0.085) * (0.55 + 0.45 * env);
            double tumble = i * 1.9 + age * (0.28 + (i % 3) * 0.07);
            double pitch = 0.75 * Math.sin(tumble * 0.63 + i);

            Vec3 tangent = new Vec3(-Math.sin(angle), 0.0, Math.cos(angle));
            Vec3 radial = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3 up = radial.scale(Math.sin(pitch)).add(0.0, Math.cos(pitch), 0.0);

            Vec3 axisA = tangent.scale(Math.cos(tumble)).add(up.scale(Math.sin(tumble))).scale(size);
            Vec3 axisB = tangent.scale(-Math.sin(tumble)).add(up.scale(Math.cos(tumble))).scale(size * 0.82);

            int rgb = i % 5 == 0 ? RGB_SAKURA_BRIGHT : RGB_SAKURA_WIND;
            int col = packColor(rgb, opacity * env, false);

            Vec3 p0 = center.subtract(axisA).subtract(axisB);
            Vec3 p1 = center.add(axisA).subtract(axisB);
            Vec3 p2 = center.add(axisA).add(axisB);
            Vec3 p3 = center.subtract(axisA).add(axisB);
            emitQuad(v, entry, light, p0, p1, p2, p3,
                0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F,
                col, col, col, col, false);
        }
    }

    private static void emitQuad(VertexConsumer v, PoseStack.Pose entry, int light,
                                 Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                 float ua, float va, float ub, float vb, float uc, float vc, float ud, float vd,
                                 int ca, int cb, int cc, int cd, boolean doubleSided) {
        Vec3 ab = b.subtract(a);
        Vec3 ac = c.subtract(a);
        Vec3 n = ab.cross(ac);
        double len = n.length();
        float nx = len > 1.0E-6 ? (float) (n.x / len) : 0.0F;
        float ny = len > 1.0E-6 ? (float) (n.y / len) : 1.0F;
        float nz = len > 1.0E-6 ? (float) (n.z / len) : 0.0F;

        vertex(v, entry, a, ua, va, ca, light, nx, ny, nz);
        vertex(v, entry, b, ub, vb, cb, light, nx, ny, nz);
        vertex(v, entry, c, uc, vc, cc, light, nx, ny, nz);
        vertex(v, entry, d, ud, vd, cd, light, nx, ny, nz);
        if (doubleSided) {
            vertex(v, entry, d, ud, vd, cd, light, -nx, -ny, -nz);
            vertex(v, entry, c, uc, vc, cc, light, -nx, -ny, -nz);
            vertex(v, entry, b, ub, vb, cb, light, -nx, -ny, -nz);
            vertex(v, entry, a, ua, va, ca, light, -nx, -ny, -nz);
        }
    }

    private static void vertex(VertexConsumer v, PoseStack.Pose entry, Vec3 p, float u, float tv,
                               int argb, int light, float nx, float ny, float nz) {
        v.addVertex(entry, (float) p.x, (float) p.y, (float) p.z)
            .setColor(argb)
            .setUv(u, tv)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
    }

    private static int packColor(int rgb, double alpha, boolean premultiplyRgb) {
        int a = Mth.clamp((int) Math.round(alpha * 255.0), 0, 255);
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        if (premultiplyRgb) {
            r = (r * a + 127) / 255;
            g = (g * a + 127) / 255;
            b = (b * a + 127) / 255;
        }
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static double endFade(double t) {
        return t > 0.0 && t < 1.0 ? Math.sin(Math.PI * t) : 0.0;
    }

    private static Vec3 polar(Vec3 axis, double angle, double radius, double y) {
        return axis.add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    @Override
    public ResourceLocation getTextureLocation(SakuraTornadoEntity tornado) {
        return WIND_TEX;
    }
}
