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
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.DivineDragonMath;
import net.xuwu.myriadcalamity.entity.SakuraTornadoEntity;

/**
 * High-FPS zero-allocation volumetric UV-scrolling 3D wind tornado renderer for Divine Dragon.
 * Uses single-pass NO_CULL additive shaders, precomputed hourglass profile LUTs, primitive scratch
 * ring buffers (zero per-frame heap allocations), and 2-tier distance LOD for 7-9 simultaneous tornadoes.
 */
public final class SakuraTornadoRenderer extends EntityRenderer<SakuraTornadoEntity> {
    private static final ResourceLocation WIND_TEX = MyriadCalamity.id("textures/effect/sakura_tornado_wind.png");
    private static final ResourceLocation STREAK_TEX = MyriadCalamity.id("textures/effect/sakura_tornado_streak.png");
    private static final ResourceLocation PETAL_TEX = MyriadCalamity.id("textures/effect/sakura_tornado_petal.png");

    private static final float HEIGHT = (float) DivineDragonMath.TORNADO_HEIGHT;
    private static final float CORE_RADIUS = (float) DivineDragonMath.TORNADO_CORE_RADIUS;
    private static final float UPDRAFT_RADIUS = (float) DivineDragonMath.TORNADO_UPDRAFT_RADIUS;
    private static final float TAU = Mth.TWO_PI;
    private static final double FAR_LOD_DIST_SQR = 62.0D * 62.0D;

    // Near / Far LOD tessellation constants (cuts per-frame quads ~3.5x-7x across 7-9 active tornadoes)
    private static final int SHELL_BANDS_NEAR = 18;
    private static final int SHELL_SIDES_NEAR = 24;
    private static final int SHELL_BANDS_FAR = 12;
    private static final int SHELL_SIDES_FAR = 16;
    private static final int SKIRT_RINGS_NEAR = 6;
    private static final int SKIRT_SIDES_NEAR = 24;
    private static final int SKIRT_RINGS_FAR = 4;
    private static final int SKIRT_SIDES_FAR = 16;
    private static final int COLLAR_COUNT_NEAR = 10;
    private static final int COLLAR_STEPS_NEAR = 18;
    private static final int COLLAR_COUNT_FAR = 7;
    private static final int COLLAR_STEPS_FAR = 12;
    private static final int INTAKE_COUNT_NEAR = 8;
    private static final int INTAKE_STEPS_NEAR = 12;
    private static final int INTAKE_COUNT_FAR = 6;
    private static final int INTAKE_STEPS_FAR = 8;
    private static final int STREAMLINE_COUNT_NEAR = 6;
    private static final int STREAMLINE_STEPS_NEAR = 24;
    private static final int STREAMLINE_COUNT_FAR = 4;
    private static final int STREAMLINE_STEPS_FAR = 16;
    private static final int RING_SEGS_NEAR = 32;
    private static final int RING_SEGS_FAR = 24;
    private static final int PETAL_COUNT_NEAR = 48;
    private static final int PETAL_COUNT_FAR = 24;

    private static final int RGB_CORE_MIST = 0x9EF5D8;
    private static final int RGB_MAIN_WIND = 0x72E4BE;
    private static final int RGB_OUTER_VEIL = 0xB8F3E2;
    private static final int RGB_SKIRT_MIST = 0x89E9C8;
    private static final int RGB_WIND_BRIGHT = 0xDCFFF2;
    private static final int RGB_SAKURA_WIND = 0xFFD0E3;
    private static final int RGB_SAKURA_BRIGHT = 0xFFF0F7;
    private static final int RGB_JADE_RING = 0x62E5BA;
    private static final int RGB_CORE_RING = 0xD8FFF0;

    // Precomputed profile LUTs (256 intervals -> eliminates ~15k Math.pow calls per tornado per frame)
    private static final int LUT_STEPS = 256;
    private static final float[] FUNNEL_R_LUT = new float[LUT_STEPS + 1];
    private static final float[] AXIS_AMP_LUT = new float[LUT_STEPS + 1];
    private static final float[] SHELL_ENV_LUT = new float[LUT_STEPS + 1];
    private static final float[] END_FADE_LUT = new float[LUT_STEPS + 1];
    private static final float[] COS_24 = new float[25];
    private static final float[] SIN_24 = new float[25];
    private static final float[] COS_16 = new float[17];
    private static final float[] SIN_16 = new float[17];
    private static final float[] ANG_24 = new float[25];
    private static final float[] ANG_16 = new float[17];

    static {
        for (int i = 0; i <= LUT_STEPS; i++) {
            double u = i / (double) LUT_STEPS;
            double baseFlare = 4.6 * Math.pow(Math.max(0.0, 1.0 - u / 0.22), 2.2);
            double crownBloom = 2.6 * Math.pow(Math.max(0.0, (u - 0.65) / 0.35), 2.0);
            FUNNEL_R_LUT[i] = (float) (3.4 + 5.6 * Math.pow(u, 0.95) + baseFlare + crownBloom);
            AXIS_AMP_LUT[i] = (float) (1.65 * Math.pow(u, 1.35));
            double ef = (u > 0.0 && u < 1.0) ? Math.sin(Math.PI * u) : 0.0;
            END_FADE_LUT[i] = (float) ef;
            SHELL_ENV_LUT[i] = (float) (Math.pow(ef, 1.35) * (0.78 + 0.22 * Math.sin(u * Math.PI * 0.85)));
        }
        for (int i = 0; i <= 24; i++) {
            float a = (i % 24) * TAU / 24.0F;
            ANG_24[i] = a;
            COS_24[i] = Mth.cos(a);
            SIN_24[i] = Mth.sin(a);
        }
        for (int i = 0; i <= 16; i++) {
            float a = (i % 16) * TAU / 16.0F;
            ANG_16[i] = a;
            COS_16[i] = Mth.cos(a);
            SIN_16[i] = Mth.sin(a);
        }
    }

    // Reusable per-renderer primitive scratch buffers (render thread only -> zero GC allocations!)
    private final float[] ringAX = new float[SHELL_SIDES_NEAR + 1];
    private final float[] ringAY = new float[SHELL_SIDES_NEAR + 1];
    private final float[] ringAZ = new float[SHELL_SIDES_NEAR + 1];
    private final float[] ringBX = new float[SHELL_SIDES_NEAR + 1];
    private final float[] ringBY = new float[SHELL_SIDES_NEAR + 1];
    private final float[] ringBZ = new float[SHELL_SIDES_NEAR + 1];

    private static final class Layers extends RenderStateShard {
        static final RenderType WIND_TRANSLUCENT = smoothTranslucent("myriad_sakura_tornado_wind", WIND_TEX);
        static final RenderType STREAK_TRANSLUCENT = smoothTranslucent("myriad_sakura_tornado_streak", STREAK_TEX);
        static final RenderType PETAL_TRANSLUCENT = smoothTranslucent("myriad_sakura_tornado_petal", PETAL_TEX);
        // NO_CULL additive glow layers halve emitted additive geometry while preserving soft linear filtering
        static final RenderType WIND_GLOW = smoothAdditive("myriad_sakura_tornado_wind_glow", WIND_TEX);
        static final RenderType STREAK_GLOW = smoothAdditive("myriad_sakura_tornado_streak_glow", STREAK_TEX);

        private Layers() {
            super("myriad_sakura_tornado_layers", () -> {}, () -> {});
        }

        private static RenderType smoothTranslucent(String name, ResourceLocation tex) {
            return RenderType.create(
                name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 4096, false, true,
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

        private static RenderType smoothAdditive(String name, ResourceLocation tex) {
            return RenderType.create(
                name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 4096, false, true,
                RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(tex, true, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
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

        float age = tornado.age(partial);
        float life = tornado.lifeProgress(partial);
        float fade = Math.min(1.0F, age / 14.0F) * Math.min(1.0F, (1.0F - life) / 0.12F);
        if (fade <= 0.01F) return;

        boolean shaders = pass == ShaderPackSupport.Pass.COLOR;
        boolean far = this.entityRenderDispatcher.distanceToSqr(tornado) > FAR_LOD_DIST_SQR;
        // Soft sky-lit lightmap keeps shaders lush & natural without neon white blowout.
        int mistLight = shaders ? LightTexture.pack(4, 15) : LightTexture.FULL_BRIGHT;
        PoseStack.Pose entry = pose.last();
        float spin = age * 0.25F;

        int shellBands = far ? SHELL_BANDS_FAR : SHELL_BANDS_NEAR;
        int shellSides = far ? SHELL_SIDES_FAR : SHELL_SIDES_NEAR;

        // Pass 1: Volumetric UV-scrolling translucent wind funnels + sweeping 3D ground vortex skirt
        VertexConsumer windMist = buffers.getBuffer(Layers.WIND_TRANSLUCENT);
        drawFunnelLayer(windMist, entry, mistLight, age, spin, shellBands, shellSides, 0.48F, 2.0F, 2.2F,
            age * 0.072F, age * 0.044F, RGB_CORE_MIST, fade * (shaders ? 0.50F : 0.72F), false);
        drawFunnelLayer(windMist, entry, mistLight, age, spin, shellBands, shellSides, 0.84F, 2.0F, 1.8F,
            age * 0.048F + 0.35F, age * 0.031F, RGB_MAIN_WIND, fade * (shaders ? 0.36F : 0.56F), false);
        if (!far) {
            drawFunnelLayer(windMist, entry, mistLight, age, spin, shellBands, shellSides, 1.16F, 1.0F, 1.4F,
                age * 0.026F + 0.72F, age * 0.018F, RGB_OUTER_VEIL, fade * (shaders ? 0.18F : 0.30F), false);
        }
        drawGroundSkirt(windMist, entry, mistLight, age, spin,
            far ? SKIRT_RINGS_FAR : SKIRT_RINGS_NEAR, far ? SKIRT_SIDES_FAR : SKIRT_SIDES_NEAR,
            fade * (shaders ? 0.40F : 0.58F));

        // Pass 2: Sculpted 3D swirling cyclone wind-bands (collars) + sweeping ground intake gust blades
        VertexConsumer streakMist = buffers.getBuffer(Layers.STREAK_TRANSLUCENT);
        drawCycloneCollars(streakMist, entry, mistLight, age, spin,
            far ? COLLAR_COUNT_FAR : COLLAR_COUNT_NEAR, far ? COLLAR_STEPS_FAR : COLLAR_STEPS_NEAR,
            fade * (shaders ? 0.52F : 0.74F), false);
        drawGroundIntakeBlades(streakMist, entry, mistLight, age, spin,
            far ? INTAKE_COUNT_FAR : INTAKE_COUNT_NEAR, far ? INTAKE_STEPS_FAR : INTAKE_STEPS_NEAR,
            fade * (shaders ? 0.48F : 0.68F), false);

        // Pass 3: Tumbling 3D notched sakura petals swept up the full 42-block cyclone
        VertexConsumer petals = buffers.getBuffer(Layers.PETAL_TRANSLUCENT);
        drawOrbitingPetals(petals, entry, mistLight, age, spin,
            far ? PETAL_COUNT_FAR : PETAL_COUNT_NEAR, fade * (shaders ? 0.84F : 0.96F));

        // Pass 4: Luminous single-pass NO_CULL additive inner wind-filament sheen
        VertexConsumer windGlow = buffers.getBuffer(Layers.WIND_GLOW);
        drawFunnelLayer(windGlow, entry, LightTexture.FULL_BRIGHT, age, spin, shellBands, shellSides, 0.52F, 2.0F, 2.4F,
            age * 0.085F + 0.18F, age * 0.052F, RGB_WIND_BRIGHT, fade * (shaders ? 0.22F : 0.36F), true);

        // Pass 5: Luminous additive cyclone collar crests, high-speed streamlines, and ground range rings
        VertexConsumer streakGlow = buffers.getBuffer(Layers.STREAK_GLOW);
        drawCycloneCollars(streakGlow, entry, LightTexture.FULL_BRIGHT, age, spin,
            far ? COLLAR_COUNT_FAR : COLLAR_COUNT_NEAR, far ? COLLAR_STEPS_FAR : COLLAR_STEPS_NEAR,
            fade * (shaders ? 0.30F : 0.48F), true);
        drawHelicalStreamlines(streakGlow, entry, age, spin,
            far ? STREAMLINE_COUNT_FAR : STREAMLINE_COUNT_NEAR, far ? STREAMLINE_STEPS_FAR : STREAMLINE_STEPS_NEAR,
            fade * (shaders ? 0.38F : 0.62F));
        drawGroundIntakeBlades(streakGlow, entry, LightTexture.FULL_BRIGHT, age, spin,
            far ? INTAKE_COUNT_FAR : INTAKE_COUNT_NEAR, far ? INTAKE_STEPS_FAR : INTAKE_STEPS_NEAR,
            fade * (shaders ? 0.28F : 0.44F), true);
        drawGroundRangeRings(streakGlow, entry, spin, far ? RING_SEGS_FAR : RING_SEGS_NEAR, fade * (shaders ? 0.45F : 0.72F));

        super.render(tornado, yaw, partial, pose, buffers, packedLight);
    }

    private static float sampleLut(float[] lut, float u) {
        float clamped = Mth.clamp(u, 0.0F, 1.0F) * LUT_STEPS;
        int idx = (int) clamped;
        if (idx >= LUT_STEPS) return lut[LUT_STEPS];
        float frac = clamped - idx;
        return lut[idx] + (lut[idx + 1] - lut[idx]) * frac;
    }

    private static float funnelRadius(float u) { return sampleLut(FUNNEL_R_LUT, u); }
    private static float axisAmp(float u) { return sampleLut(AXIS_AMP_LUT, u); }
    private static float shellEnv(float u) { return sampleLut(SHELL_ENV_LUT, u); }
    private static float endFade(float t) { return sampleLut(END_FADE_LUT, t); }

    private static float radialWave(float u, float angle, float spin) {
        return 1.0F
            + 0.075F * Mth.sin(3.0F * angle - u * 10.0F - spin * 1.5F)
            + 0.035F * Mth.cos(5.0F * angle + u * 14.0F - spin * 2.1F);
    }

    private void drawFunnelLayer(VertexConsumer v, PoseStack.Pose entry, int light, float age, float spin,
                                 int bands, int sides, float scale, float uRepeat, float vRepeat,
                                 float uScroll, float vScroll, int rgb, float opacity, boolean additive) {
        float[] lx = ringAX, ly = ringAY, lz = ringAZ;
        float[] ux = ringBX, uy = ringBY, uz = ringBZ;

        fillFunnelRing(lx, ly, lz, sides, 0.0F, scale, age, spin);
        int lowerColor = packColor(rgb, 0.0F, additive);
        float lowerV = vScroll;
        float invSides = 1.0F / sides;

        for (int band = 1; band <= bands; band++) {
            float u = band / (float) bands;
            fillFunnelRing(ux, uy, uz, sides, u, scale, age, spin);
            int upperColor = packColor(rgb, opacity * shellEnv(u), additive);
            float upperV = vScroll - u * vRepeat;

            for (int seg = 0; seg < sides; seg++) {
                float u0 = uScroll + (seg * invSides) * uRepeat;
                float u1 = uScroll + ((seg + 1) * invSides) * uRepeat;
                emitQuad(v, entry, light,
                    lx[seg], ly[seg], lz[seg],
                    lx[seg + 1], ly[seg + 1], lz[seg + 1],
                    ux[seg + 1], uy[seg + 1], uz[seg + 1],
                    ux[seg], uy[seg], uz[seg],
                    u0, lowerV, u1, lowerV, u1, upperV, u0, upperV,
                    lowerColor, lowerColor, upperColor, upperColor);
            }
            float[] tx = lx; lx = ux; ux = tx;
            float[] ty = ly; ly = uy; uy = ty;
            float[] tz = lz; lz = uz; uz = tz;
            lowerColor = upperColor;
            lowerV = upperV;
        }
    }

    private static void fillFunnelRing(float[] rx, float[] ry, float[] rz, int sides,
                                       float u, float scale, float age, float spin) {
        float amp = axisAmp(u);
        float phase = age * 0.105F - u * 4.1F;
        float ax = Mth.cos(phase) * amp;
        float az = Mth.sin(phase) * amp;
        float baseR = funnelRadius(u) * scale;
        float y = u * HEIGHT;
        float[] cosT = (sides == 24) ? COS_24 : COS_16;
        float[] sinT = (sides == 24) ? SIN_24 : SIN_16;
        float[] angT = (sides == 24) ? ANG_24 : ANG_16;
        for (int seg = 0; seg <= sides; seg++) {
            float r = baseR * radialWave(u, angT[seg], spin);
            rx[seg] = ax + cosT[seg] * r;
            ry[seg] = y;
            rz[seg] = az + sinT[seg] * r;
        }
    }

    /** Sweeping 3D curved vortex dust/mist skirt curling off the floor from UPDRAFT_RADIUS into the waist. */
    private void drawGroundSkirt(VertexConsumer v, PoseStack.Pose entry, int light,
                                 float age, float spin, int rings, int sides, float opacity) {
        float[] px = ringAX, py = ringAY, pz = ringAZ;
        float[] cx = ringBX, cy = ringBY, cz = ringBZ;

        fillSkirtRing(px, py, pz, sides, 0.0F, age, spin);
        int prevColor = packColor(RGB_SKIRT_MIST, 0.0F, false);
        float prevV = age * 0.05F;
        float invSides = 1.0F / sides;

        for (int r = 1; r <= rings; r++) {
            float t = r / (float) rings;
            fillSkirtRing(cx, cy, cz, sides, t, age, spin);
            float env = endFade(t);
            int currColor = packColor(RGB_SKIRT_MIST, opacity * env * env, false);
            float currV = age * 0.05F - t * 1.1F;

            for (int seg = 0; seg < sides; seg++) {
                float u0 = age * 0.042F + (seg * invSides) * 2.0F;
                float u1 = age * 0.042F + ((seg + 1) * invSides) * 2.0F;
                emitQuad(v, entry, light,
                    px[seg], py[seg], pz[seg],
                    px[seg + 1], py[seg + 1], pz[seg + 1],
                    cx[seg + 1], cy[seg + 1], cz[seg + 1],
                    cx[seg], cy[seg], cz[seg],
                    u0, prevV, u1, prevV, u1, currV, u0, currV,
                    prevColor, prevColor, currColor, currColor);
            }
            float[] tx = px; px = cx; cx = tx;
            float[] ty = py; py = cy; cy = ty;
            float[] tz = pz; pz = cz; cz = tz;
            prevColor = currColor;
            prevV = currV;
        }
    }

    private static void fillSkirtRing(float[] rx, float[] ry, float[] rz, int sides, float t, float age, float spin) {
        float radius = Mth.lerp((float) Math.pow(t, 0.82), UPDRAFT_RADIUS + 1.2F, CORE_RADIUS * 0.78F);
        float y = 0.08F + 5.6F * t * t * Mth.sqrt(Math.max(0.0F, t));
        float u = y / HEIGHT;
        float amp = axisAmp(u) * t;
        float phase = age * 0.105F - u * 4.1F;
        float ax = Mth.cos(phase) * amp;
        float az = Mth.sin(phase) * amp;
        float[] cosT = (sides == 24) ? COS_24 : COS_16;
        float[] sinT = (sides == 24) ? SIN_24 : SIN_16;
        float[] angT = (sides == 24) ? ANG_24 : ANG_16;
        for (int seg = 0; seg <= sides; seg++) {
            float wave = 1.0F + 0.06F * Mth.sin(4.0F * angT[seg] - spin * 1.8F - t * 4.0F);
            float r = radius * wave;
            rx[seg] = ax + cosT[seg] * r;
            ry[seg] = y;
            rz[seg] = az + sinT[seg] * r;
        }
    }

    /** Dramatic tilted, rising 3D cyclone wind-slash collars wrapping around the swaying funnel. */
    private static void drawCycloneCollars(VertexConsumer v, PoseStack.Pose entry, int light,
                                           float age, float spin, int count, int steps, float opacity, boolean additive) {
        for (int i = 0; i < count; i++) {
            boolean sakura = i % 4 == 3;
            int rgb = sakura ? (additive ? RGB_SAKURA_BRIGHT : RGB_SAKURA_WIND)
                : (additive ? RGB_WIND_BRIGHT : (i % 2 == 0 ? RGB_CORE_MIST : RGB_MAIN_WIND));

            float speed = 0.0085F + (i % 3) * 0.0022F;
            float uBase = (i / (float) count + age * speed) % 1.0F;
            float lifeEnv = endFade(uBase);
            if (lifeEnv <= 0.02F) continue;

            float radiusScale = 0.94F + (i % 3) * 0.16F;
            float sweep = (165.0F + (i % 4) * 22.0F) * Mth.DEG_TO_RAD;
            float direction = sakura ? -1.0F : 1.0F;
            float startAngle = i * 2.18F + direction * spin * (1.10F + (i % 3) * 0.14F);
            float riseSpan = 0.085F + (i % 3) * 0.018F;
            float bandHeight = (2.4F + (i % 4) * 0.55F) * (0.75F + 0.45F * uBase);
            float outwardFlare = 0.55F + (i % 3) * 0.25F;

            float pbx = 0, pby = 0, pbz = 0;
            float ptx = 0, pty = 0, ptz = 0;
            int prevCol = 0;
            float prevU = 0.0F;

            for (int step = 0; step <= steps; step++) {
                float t = step / (float) steps;
                float u = Mth.clamp(uBase + (t - 0.5F) * riseSpan, 0.01F, 0.99F);
                float angle = startAngle + direction * sweep * t;
                float efT = endFade(t);
                float r = funnelRadius(u) * radiusScale + outwardFlare * efT;
                float halfH = (bandHeight * 0.5F) * (0.45F + 0.55F * efT);
                float radialTilt = halfH * 0.34F;

                float amp = axisAmp(u);
                float phase = age * 0.105F - u * 4.1F;
                float ax = Mth.cos(phase) * amp;
                float az = Mth.sin(phase) * amp;
                float y = u * HEIGHT;

                float aBot = angle - direction * 0.06F;
                float aTop = angle + direction * 0.06F;
                float rBot = r - radialTilt;
                float rTop = r + radialTilt;
                float bx = ax + Mth.cos(aBot) * rBot;
                float by = Math.max(0.10F, y - halfH);
                float bz = az + Mth.sin(aBot) * rBot;
                float tx = ax + Mth.cos(aTop) * rTop;
                float ty = Math.min(HEIGHT, y + halfH);
                float tz = az + Mth.sin(aTop) * rTop;

                float alpha = opacity * lifeEnv * Mth.sqrt(efT) * (sakura ? 0.88F : 1.0F);
                int col = packColor(rgb, alpha, additive);

                if (step > 0) {
                    emitQuad(v, entry, light,
                        pbx, pby, pbz, bx, by, bz, tx, ty, tz, ptx, pty, ptz,
                        prevU, 1.0F, t, 1.0F, t, 0.0F, prevU, 0.0F,
                        prevCol, col, col, prevCol);
                }
                pbx = bx; pby = by; pbz = bz;
                ptx = tx; pty = ty; ptz = tz;
                prevCol = col;
                prevU = t;
            }
        }
    }

    /** Fast soaring helical wind-filaments tracing the fastest streamlines up the funnel. */
    private static void drawHelicalStreamlines(VertexConsumer v, PoseStack.Pose entry,
                                               float age, float spin, int count, int steps, float opacity) {
        for (int s = 0; s < count; s++) {
            boolean sakura = s % 3 == 2;
            int rgb = sakura ? RGB_SAKURA_BRIGHT : RGB_WIND_BRIGHT;
            float dir = sakura ? -1.0F : 1.0F;
            float baseAngle = s * TAU / count + dir * spin * (1.45F + (s % 2) * 0.25F);
            float twist = dir * TAU * (sakura ? 1.45F : 2.15F);
            float clearance = sakura ? 0.95F : 0.45F + (s % 2) * 0.35F;
            float halfW = sakura ? 0.72F : 0.88F;

            float pbx = 0, pby = 0, pbz = 0;
            float ptx = 0, pty = 0, ptz = 0;
            int prevCol = 0;
            float prevU = 0.0F;

            for (int step = 0; step <= steps; step++) {
                float t = step / (float) steps;
                float u = 0.02F + 0.95F * t;
                float angle = baseAngle + twist * t + 0.18F * Mth.sin(t * TAU + s);
                float r = funnelRadius(u) * radialWave(u, angle, spin) + clearance;
                float amp = axisAmp(u);
                float phase = age * 0.105F - u * 4.1F;
                float ax = Mth.cos(phase) * amp;
                float az = Mth.sin(phase) * amp;
                float y = u * HEIGHT;
                float efT = endFade(t);
                float w = halfW * (0.4F + 0.6F * efT);
                float ca = Mth.cos(angle);
                float sa = Mth.sin(angle);
                float rBot = r - w * 0.22F;
                float rTop = r + w * 0.22F;
                float bx = ax + ca * rBot;
                float by = Math.max(0.08F, y - w);
                float bz = az + sa * rBot;
                float tx = ax + ca * rTop;
                float ty = Math.min(HEIGHT, y + w);
                float tz = az + sa * rTop;

                float pulse = 0.62F + 0.38F * Mth.sin(t * TAU * 1.5F - age * 0.32F + s);
                int col = packColor(rgb, opacity * efT * pulse * (sakura ? 0.85F : 1.0F), true);

                if (step > 0) {
                    emitQuad(v, entry, LightTexture.FULL_BRIGHT,
                        pbx, pby, pbz, bx, by, bz, tx, ty, tz, ptx, pty, ptz,
                        prevU, 1.0F, t, 1.0F, t, 0.0F, prevU, 0.0F,
                        prevCol, col, col, prevCol);
                }
                pbx = bx; pby = by; pbz = bz;
                ptx = tx; pty = ty; ptz = tz;
                prevCol = col;
                prevU = t;
            }
        }
    }

    /** Sweeping 3D ground-intake wind blades whipping off the cloud floor into the funnel base. */
    private static void drawGroundIntakeBlades(VertexConsumer v, PoseStack.Pose entry, int light,
                                               float age, float spin, int count, int steps, float opacity, boolean additive) {
        for (int i = 0; i < count; i++) {
            boolean sakura = i % 3 == 0;
            int rgb = sakura ? (additive ? RGB_SAKURA_BRIGHT : RGB_SAKURA_WIND)
                : (additive ? RGB_WIND_BRIGHT : RGB_CORE_MIST);
            float phaseStart = i * TAU / count + spin * 1.15F;

            float pix = 0, piy = 0, piz = 0;
            float pox = 0, poy = 0, poz = 0;
            int prevCol = 0;
            float prevU = 0.0F;

            for (int step = 0; step <= steps; step++) {
                float t = step / (float) steps;
                float angle = phaseStart + 2.35F * t * (0.65F + 0.35F * t);
                float r = Mth.lerp(t, UPDRAFT_RADIUS + 0.8F, CORE_RADIUS * 0.72F);
                float t2 = t * t;
                float y = 0.14F + 4.8F * t2 * t;
                float efT = endFade(t);
                float w = (1.15F - 0.35F * t) * (0.35F + 0.65F * efT);

                float u = y / HEIGHT;
                float amp = axisAmp(u) * t;
                float aPhase = age * 0.105F - u * 4.1F;
                float ax = Mth.cos(aPhase) * amp;
                float az = Mth.sin(aPhase) * amp;
                float ca = Mth.cos(angle);
                float sa = Mth.sin(angle);

                float radialW = w * (1.0F - 0.65F * t2);
                float ix = ax + ca * (r - radialW);
                float iy = y + w * 0.75F * t2;
                float iz = az + sa * (r - radialW);
                float ox = ax + ca * (r + radialW);
                float oy = Math.max(0.06F, y - w * 0.45F * t2);
                float oz = az + sa * (r + radialW);

                int col = packColor(rgb, opacity * efT * (sakura ? 0.85F : 1.0F), additive);

                if (step > 0) {
                    emitQuad(v, entry, light,
                        pix, piy, piz, ix, iy, iz, ox, oy, oz, pox, poy, poz,
                        prevU, 0.0F, t, 0.0F, t, 1.0F, prevU, 1.0F,
                        prevCol, col, col, prevCol);
                }
                pix = ix; piy = iy; piz = iz;
                pox = ox; poy = oy; poz = oz;
                prevCol = col;
                prevU = t;
            }
        }
    }

    /** Sleek glowing ground wind rings marking the benign outer updraft (10.2) and damaging inner core (5.0). */
    private static void drawGroundRangeRings(VertexConsumer v, PoseStack.Pose entry, float spin, int segs, float opacity) {
        drawWindRing(v, entry, UPDRAFT_RADIUS, 0.14F, 0.85F, spin * 0.45F, segs, RGB_JADE_RING, opacity * 0.62F);
        drawWindRing(v, entry, CORE_RADIUS, 0.24F, 0.72F, -spin * 0.95F, segs, RGB_CORE_RING, opacity * 0.95F);
    }

    private static void drawWindRing(VertexConsumer v, PoseStack.Pose entry, float radius, float y,
                                     float halfWidth, float phase, int segs, int rgb, float opacity) {
        int col = packColor(rgb, opacity, true);
        float rIn = radius - halfWidth;
        float rOut = radius + halfWidth;
        int arcSegs = Math.max(1, segs / 4);
        float invArc = 1.0F / arcSegs;
        for (int i = 0; i < segs; i++) {
            float a0 = phase + i * TAU / segs;
            float a1 = phase + (i + 1) * TAU / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float u0 = (i % arcSegs) * invArc;
            float u1 = ((i % arcSegs) + 1) * invArc;
            emitQuad(v, entry, LightTexture.FULL_BRIGHT,
                c0 * rIn, y, s0 * rIn,
                c1 * rIn, y, s1 * rIn,
                c1 * rOut, y, s1 * rOut,
                c0 * rOut, y, s0 * rOut,
                u0, 0.0F, u1, 0.0F, u1, 1.0F, u0, 1.0F,
                col, col, col, col);
        }
    }

    /** Tumbling 3D notched sakura petals carried violently up and around the swaying 42-block cyclone. */
    private static void drawOrbitingPetals(VertexConsumer v, PoseStack.Pose entry, int light,
                                           float age, float spin, int count, float opacity) {
        for (int i = 0; i < count; i++) {
            float speed = 0.011F + (i % 4) * 0.0022F;
            float u = (i / (float) count + age * speed) % 1.0F;
            float env = endFade(u);
            if (env <= 0.02F) continue;

            float angle = i * 2.39996F + spin * (1.08F + (i % 5) * 0.14F) + u * 8.5F;
            float r = funnelRadius(u) * radialWave(u, angle, spin) + 0.55F + (i % 6) * 0.42F;
            float amp = axisAmp(u);
            float phase = age * 0.105F - u * 4.1F;
            float ca = Mth.cos(angle), sa = Mth.sin(angle);
            float cx = Mth.cos(phase) * amp + ca * r;
            float cy = u * HEIGHT;
            float cz = Mth.sin(phase) * amp + sa * r;

            float size = (0.34F + (i % 5) * 0.085F) * (0.55F + 0.45F * env);
            float tumble = i * 1.9F + age * (0.28F + (i % 3) * 0.07F);
            float pitch = 0.75F * Mth.sin(tumble * 0.63F + i);
            float ct = Mth.cos(tumble), st = Mth.sin(tumble);
            float cp = Mth.cos(pitch), sp = Mth.sin(pitch);

            // tangent = (-sa, 0, ca), up = (ca*sp, cp, sa*sp)
            float upX = ca * sp, upY = cp, upZ = sa * sp;
            float aX = (-sa * ct + upX * st) * size;
            float aY = (upY * st) * size;
            float aZ = (ca * ct + upZ * st) * size;

            float sizeB = size * 0.82F;
            float bX = (sa * st + upX * ct) * sizeB;
            float bY = (upY * ct) * sizeB;
            float bZ = (-ca * st + upZ * ct) * sizeB;

            int rgb = i % 5 == 0 ? RGB_SAKURA_BRIGHT : RGB_SAKURA_WIND;
            int col = packColor(rgb, opacity * env, false);

            emitQuad(v, entry, light,
                cx - aX - bX, cy - aY - bY, cz - aZ - bZ,
                cx + aX - bX, cy + aY - bY, cz + aZ - bZ,
                cx + aX + bX, cy + aY + bY, cz + aZ + bZ,
                cx - aX + bX, cy - aY + bY, cz - aZ + bZ,
                0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F,
                col, col, col, col);
        }
    }

    private static void emitQuad(VertexConsumer v, PoseStack.Pose entry, int light,
                                 float ax, float ay, float az,
                                 float bx, float by, float bz,
                                 float cx, float cy, float cz,
                                 float dx, float dy, float dz,
                                 float ua, float va, float ub, float vb, float uc, float vc, float ud, float vd,
                                 int ca, int cb, int cc, int cd) {
        float abx = bx - ax, aby = by - ay, abz = bz - az;
        float acx = cx - ax, acy = cy - ay, acz = cz - az;
        float nx = aby * acz - abz * acy;
        float ny = abz * acx - abx * acz;
        float nz = abx * acy - aby * acx;
        float lenSq = nx * nx + ny * ny + nz * nz;
        if (lenSq > 1.0E-8F) {
            float inv = 1.0F / Mth.sqrt(lenSq);
            nx *= inv;
            ny *= inv;
            nz *= inv;
        } else {
            nx = 0.0F;
            ny = 1.0F;
            nz = 0.0F;
        }

        v.vertex(entry.pose(), ax, ay, az).color(ca).uv(ua, va).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(entry.normal(), nx, ny, nz).endVertex();
        v.vertex(entry.pose(), bx, by, bz).color(cb).uv(ub, vb).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(entry.normal(), nx, ny, nz).endVertex();
        v.vertex(entry.pose(), cx, cy, cz).color(cc).uv(uc, vc).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(entry.normal(), nx, ny, nz).endVertex();
        v.vertex(entry.pose(), dx, dy, dz).color(cd).uv(ud, vd).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(entry.normal(), nx, ny, nz).endVertex();
    }

    private static int packColor(int rgb, float alpha, boolean premultiplyRgb) {
        int a = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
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

    @Override
    public ResourceLocation getTextureLocation(SakuraTornadoEntity tornado) {
        return WIND_TEX;
    }
}
