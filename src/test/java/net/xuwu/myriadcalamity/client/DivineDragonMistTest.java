package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class DivineDragonMistTest {
    private record Sample(float x, float y, float z, int color) {
        int alpha() { return color >>> 24; }
        int rgb() { return color & 0xFFFFFF; }
        double radius() { return Math.hypot(x, z); }
    }

    private static final class Vertices implements VertexConsumer {
        final List<Sample> samples = new ArrayList<>();
        private float x, y, z;

        @Override public VertexConsumer addVertex(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        @Override public VertexConsumer setColor(int color) {
            samples.add(new Sample(x, y, z, color));
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            return setColor(a << 24 | r << 16 | g << 8 | b);
        }

        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float width) { return this; }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    public static void main(String[] args) {
        Matrix4f pose = new Matrix4f();
        for (boolean shader : new boolean[]{false, true}) {
            var curtains = new Vertices();
            DivineDragonVfx.renderIntroMistCurtains(curtains, pose, Vec3.ZERO, 45F, 1F, 1F, shader);
            int peak = curtains.samples.stream().mapToInt(Sample::alpha).max().orElseThrow();
            check(peak > 0 && peak <= Math.round((shader ? .085F : .187F) * 255), "Mist respects the opacity limit");
            int tint = shader ? 0x425670 : 0xA0B8CE;
            check(curtains.samples.stream().allMatch(s -> s.rgb() == tint), "Curtains and decks share the correct flash palette");
            for (double edge : new double[]{-2.5, 40, 44.5, 49, 53.5, 58}) {
                var rim = curtains.samples.stream().filter(s -> s.y() == edge).toList();
                check(!rim.isEmpty() && rim.stream().allMatch(s -> s.alpha() == 0), "Every vertical veil rim fades to zero at y=" + edge);
            }
            for (double deck : new double[]{2.0, 7.5}) {
                var samples = curtains.samples.stream().filter(s -> s.y() == deck).toList();
                check(samples.stream().anyMatch(s -> s.alpha() > 0), "Each ground deck has visible interior mist");
                for (double radius : new double[]{12.0, 86.0}) {
                    var rim = samples.stream().filter(s -> Math.abs(s.radius() - radius) < .0001).toList();
                    check(!rim.isEmpty() && rim.stream().allMatch(s -> s.alpha() == 0), "Each ground deck fades to zero at both rims");
                }
            }

            var canopy = new Vertices();
            DivineDragonVfx.renderIntroThunderheads(canopy, pose, Vec3.ZERO, 45F, 1F, 1F, shader);
            check(canopy.samples.stream().anyMatch(s -> s.radius() == 0 && s.alpha() > 0
                && s.rgb() == (shader ? 0x324660 : 0x7898B8)), "The canopy center uses the correct flash palette");
            check(canopy.samples.stream().allMatch(s -> s.alpha() <= Math.round((shader ? .40F : .66F) * 255)
                && (s.radius() < 146 || s.alpha() == 0)), "Canopy opacity fades out at the perimeter");
        }

        var mist = new Vertices();
        var bolts = new Vertices();
        var combined = new Vertices();
        DivineDragonVfx.introStormMist(mist, pose, Vec3.ZERO, 90F, 1F, 1F, 313);
        DivineDragonVfx.introStormBolts(bolts, pose, Vec3.ZERO, 90F, 1F, 1F, 313);
        DivineDragonVfx.introStormAndMegaBolt(combined, pose, Vec3.ZERO, 90F, 1F, 1F, 313);
        check(mist.samples.stream().allMatch(s -> s.y() < 90), "The mist stage omits the lightning pillar");
        check(bolts.samples.stream().anyMatch(s -> s.y() > 150), "The bolts stage contains the lightning pillar");
        mist.samples.addAll(bolts.samples);
        check(combined.samples.equals(mist.samples), "The combined renderer preserves mist-before-bolts order");
        System.out.println("DivineDragonMistTest passed");
    }
}
