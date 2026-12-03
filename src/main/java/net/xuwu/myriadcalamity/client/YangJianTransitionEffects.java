package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.entity.YangJian;
import net.xuwu.myriadcalamity.entity.YangJianTransition;
import org.joml.Matrix4f;

/** Giant Thunder Axe transition VFX: ascent updraft, converging axe lightning, 360° golden swath, and dual jumpable waves. */
final class YangJianTransitionEffects {
    private static final Vec3 X_AXIS = new Vec3(1, 0, 0);
    private static final Vec3 Z_AXIS = new Vec3(0, 0, 1);
    private static final int WAVE_SEGMENTS = 128;
    private static final double WAVE_BASE_HEIGHT = .065;
    private static final double WAVE_CREST_HEIGHT = .35;

    static void weapon(YangJian boss,YangJianModel model,float partial,VertexConsumer v,Matrix4f m) {
        float age=boss.actionAge(partial);
        if(age<0 || age>=YangJianTransition.DURATION)return;

        // 1. Celestial updraft helix while Yang Jian ascends into the cloud sky (0..28)
        if(age<YangJianTransition.SUMMON_START+6) {
            float asc=Mth.clamp(age/YangJianTransition.ASCEND_END,0,1);
            double fade=age<YangJianTransition.ASCEND_END?Math.sin(asc*Math.PI*.85+.15):Math.max(0,1-(age-YangJianTransition.ASCEND_END)/6.0);
            for(int strand=0;strand<3;strand++) {
                Vec3 prev=null;
                for(int i=0;i<=10;i++) {
                    double t=i/10.0;
                    double ang=strand*Math.PI*2/3+age*.28+t*Math.PI*1.8;
                    double rad=1.35*(1-t*.48);
                    Vec3 p=new Vec3(Math.cos(ang)*rad,t*3.6-.3,Math.sin(ang)*rad);
                    if(prev!=null) {
                        YangJianVisuals.wake(v,m,prev,p,.03,.075,YangJianVisuals.GOLD,fade*t*.6,fade*t);
                    }
                    prev=p;
                }
            }
            YangJianVisuals.ring(v,m,new Vec3(0,.15,0),.8+asc*1.6,.065,alpha(165*fade,0xFFE58C));
        }

        if(age<YangJianTransition.SUMMON_START)return;
        float yaw=Mth.rotLerp(partial,boss.yBodyRotO,boss.yBodyRot);
        float charge=(float)Math.min(1,YangJianTransition.weaponScale(age)/3);
        Vec3 grip=model.heldWeaponPoint(yaw,0,0,0);
        Vec3 crown=model.heldWeaponPoint(yaw,0,-47F/16,0);
        Vec3 left=model.heldWeaponPoint(yaw,-16F/16,-33F/16,0);
        Vec3 right=model.heldWeaponPoint(yaw,16F/16,-33F/16,0);

        // 2. Converging sky-to-axe materialization lightning & halo burst (24..42)
        if(age<YangJianTransition.SUMMON_END+4) {
            float st=Mth.clamp((age-YangJianTransition.SUMMON_START)/(float)(YangJianTransition.SUMMON_END-YangJianTransition.SUMMON_START),0,1);
            double sf=age<=YangJianTransition.SUMMON_END?1:Math.max(0,1-(age-YangJianTransition.SUMMON_END)/4.0);
            YangJianVisuals.flare(v,m,crown,X_AXIS,Z_AXIS,.45+st*1.35,sf*.95,YangJianVisuals.GOLD);
            YangJianVisuals.ring(v,m,crown,2.4*(1-st*.65),.08,alpha(200*sf,0xFFF0A6));
            for(int i=0;i<4;i++) {
                double a=i*Math.PI/2+age*.14;
                Vec3 outer=crown.add(Math.cos(a)*(2.8-st*1.5),1.8-st*.9,Math.sin(a)*(2.8-st*1.5));
                YangJianVisuals.bolt(v,m,outer,crown,.055,.32,age+i*5,boss.getId()+i*23,YangJianVisuals.GOLD,sf*.85,false);
            }
        }

        // Crackling giant thunder-axe weapon aura
        lightning(v,m,grip,crown,age,.14*charge,alpha(215*charge,0xFFF2A9));
        lightning(v,m,left,crown,age+11,.18*charge,alpha(245*charge,0xFFF8D8));
        lightning(v,m,crown,right,age+29,.18*charge,alpha(245*charge,0xFFF8D8));
        lightning(v,m,left,right,age+41,.20*charge,alpha(190*charge,0xFFDA75));
        for(int i=0;i<5;i++) {
            double turn=age*.07+i*Math.PI*2/5;
            Vec3 end=crown.add(Math.cos(turn)*.92*charge,.45*Math.sin(turn*2),Math.sin(turn)*.92*charge);
            lightning(v,m,crown,end,age+i*17,.12*charge,alpha(180*charge,0xFFD65B));
        }

        // 3. Colossal multi-layered 360° giant axe sweep trail (40..76)
        if(age>=YangJianTransition.SWEEP_START && age<YangJianTransition.IMPACT+5) {
            float head=Math.min(age,YangJianTransition.IMPACT);
            float tail=Math.max(YangJianTransition.SWEEP_START,head-10);
            float fade=age>YangJianTransition.IMPACT?1-(age-YangJianTransition.IMPACT)/5F:1;
            int samples=24;
            for(int i=0;i<samples;i++) {
                float fA=i/(float)samples, fB=(i+1)/(float)samples;
                float a=Mth.lerp(fA,tail,head), b=Mth.lerp(fB,tail,head);
                Vec3 offsetA=new Vec3(0,YangJianTransition.height(a)-YangJianTransition.height(age),0);
                Vec3 offsetB=new Vec3(0,YangJianTransition.height(b)-YangJianTransition.height(age),0);
                Vec3 outerA=model.transitionWeaponPoint(a,yaw,0,-47F/16,0).add(offsetA);
                Vec3 outerB=model.transitionWeaponPoint(b,yaw,0,-47F/16,0).add(offsetB);
                Vec3 innerA=model.transitionWeaponPoint(a,yaw,0,-26F/16,0).add(offsetA);
                Vec3 innerB=model.transitionWeaponPoint(b,yaw,0,-26F/16,0).add(offsetB);
                YangJianVisuals.bladeArc(v,m,innerA,outerA,innerB,outerB,
                    YangJianVisuals.GOLD,fade*fA*1.15,fade*fB*1.15);
                beam(v,m,outerA,outerB,.055,alpha(fade*fB*245,0xFFFCE6));
                if(i%6==4 && fade>.4) {
                    Vec3 sparkTip=outerB.add(outerB.subtract(innerB).normalize().scale(.85));
                    YangJianVisuals.bolt(v,m,outerB,sparkTip,.038,.22,age+i,boss.getId()+i*19,
                        YangJianVisuals.GOLD,fade*fB*.85,false);
                }
            }
        }
    }

    /** Called from the world render stage, including when the airborne boss is outside the camera. */
    static void ground(YangJian boss, float partial, PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
        if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) return;
        float age = boss.actionAge(partial);
        if (age < 0 || age >= YangJianTransition.DURATION) return;
        Vec3 center = boss.transitionCenter();
        double radius = boss.transitionRadius();
        if (!Double.isFinite(center.x + center.y + center.z + radius) || radius <= 0 || radius > 40) return;

        boolean showRange = MyriadConfig.showYangJianAttackIndicators();
        boolean ascending = age < YangJianTransition.ASCEND_END;
        float impactAge = age - YangJianTransition.IMPACT;
        boolean impacting = impactAge >= 0 && impactAge < 14;
        boolean rangePreview = showRange && age >= YangJianTransition.SUMMON_START && age < YangJianTransition.IMPACT;
        boolean impactFlash = showRange && impacting && impactAge < 10;

        // Both pulses share the server's radius and the same clipped ground band.
        double wave = YangJianTransition.waveRadius(age);
        double inner = Math.max(0, wave - YangJianTransition.WAVE_HALF_WIDTH);
        double outer = Math.min(radius, wave + YangJianTransition.WAVE_HALF_WIDTH);
        boolean waving = wave >= 0 && outer > inner;
        boolean translucent = rangePreview || impactFlash || waving;
        boolean additive = ascending || impacting || waving;
        if (!translucent && !additive) return;

        pose.pushPose();
        pose.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        Matrix4f m = pose.last().pose();

        // In 1.20.1, switching to the additive layer ends the shared translucent batch.
        if (translucent) {
            VertexConsumer v = CombatEffectRenderLayer.translucentBuffer(buffers);
            if (rangePreview) {
                float progress = Mth.clamp((age - YangJianTransition.SUMMON_START)
                    / (YangJianTransition.IMPACT - YangJianTransition.SUMMON_START), 0, 1);
                disk(v, m, radius, .048, alpha(24 + progress * 36, 0xD79D15));
                ring(v, m, radius, .085, .061, alpha(170 + progress * 75, 0xFFE38B));
                for (int i = 1; i <= 3; i++) {
                    ring(v, m, radius * i / 4, .035, .058, alpha(40 + progress * 55, 0xFFE39A));
                }
                ring(v, m, radius * (1 - progress), .095, .071, alpha(135 + progress * 95, 0xFFF6C7));
            } else if (impactFlash) {
                double fade = 1 - impactAge / 10;
                disk(v, m, radius, .07, alpha(105 * fade, 0xFFF3B5));
                ring(v, m, radius, .16, .10, alpha(230 * fade, 0xFFFDEB));
            }
            if (waving) {
                ring(v, m, (inner + outer) / 2, (outer - inner) / 2, .082, alpha(118, 0xE8A832));
                waveWall(v, m, inner, outer);
            }
        }

        if (additive) {
            VertexConsumer va = CombatEffectRenderLayer.additiveBuffer(buffers);
            if (ascending) {
                float t = age / YangJianTransition.ASCEND_END;
                YangJianVisuals.impactShockRing(va, m, Vec3.ZERO, 1.2 + t * 5.5, .28 * (1 - t), .35,
                    YangJianVisuals.GOLD, (1 - t) * .85);
                ring(va, m, .75 + t * 2.4, .045, .075, alpha(95 * (1 - t), 0xFFE58C));
            }
            if (impacting) {
                YangJianLightningEffects.strike(va, m, Vec3.ZERO, 16, 3.8, .36, impactAge, 0, boss.getId(),
                    YangJianVisuals.GOLD, 1);
                double burstFade = Math.pow(1 - impactAge / 14.0, 1.25);
                for (int i = 0; i < 4; i++) {
                    double angle = i * Math.PI / 2 + .4;
                    Vec3 point = polar(angle, 2.6, 0);
                    YangJianLightningEffects.strike(va, m, point, 13, 1.9, .18, impactAge, 0, boss.getId() + i * 53,
                        YangJianVisuals.GOLD, burstFade * .78);
                }
                YangJianVisuals.flare(va, m, new Vec3(0, .12, 0), X_AXIS, Z_AXIS, 1.8 + impactAge * .52,
                    burstFade * .95, YangJianVisuals.GOLD);
                YangJianVisuals.impactShockRing(va, m, Vec3.ZERO, 1.0 + impactAge * 1.08, .48 * burstFade, .60,
                    YangJianVisuals.GOLD, burstFade);
                if (impactAge < 9) {
                    double innerFade = 1 - impactAge / 9.0;
                    YangJianVisuals.impactShockRing(va, m, Vec3.ZERO, .55 + impactAge * .72, .30 * innerFade, .34,
                        YangJianVisuals.GOLD, innerFade * .85);
                }
            }
            if (waving) {
                ring(va, m, wave, .11, WAVE_CREST_HEIGHT, alpha(245, 0xFFFBE2));
                ring(va, m, inner, .055, .11, alpha(145, 0xFFD974));
                ring(va, m, outer, .055, .09, alpha(135, 0xFFB940));
                double crest = (inner + outer) / 2;
                waveCrest(va, m, inner, crest, outer);
                double waveAge = age - (age < YangJianTransition.WAVE_START
                    ? YangJianTransition.EARLY_WAVE_START : YangJianTransition.WAVE_START);
                waveSparks(va, m, crest, waveAge, boss.getId());
            }
        }

        if (buffers instanceof MultiBufferSource.BufferSource bs) CombatEffectRenderLayer.flush(bs);
        pose.popPose();
    }

    private static void waveWall(VertexConsumer v, Matrix4f m, double inner, double outer) {
        double crest = (inner + outer) / 2;
        waveSlope(v, m, outer, WAVE_BASE_HEIGHT, 0x66F7B844, crest, WAVE_CREST_HEIGHT, 0xE8FFF6C8);
        waveSlope(v, m, crest, WAVE_CREST_HEIGHT, 0xC8FFE28A, inner, WAVE_BASE_HEIGHT, 0x22E89B2A);
    }

    private static void waveCrest(VertexConsumer v, Matrix4f m, double inner, double crest, double outer) {
        double stripFraction = .18;
        double stripEdgeHeight = Mth.lerp(stripFraction, WAVE_CREST_HEIGHT, WAVE_BASE_HEIGHT);
        waveSlope(v, m, Mth.lerp(stripFraction, crest, outer), stripEdgeHeight, 0x00FFC04F,
            crest, WAVE_CREST_HEIGHT, 0xCEFFF4BA);
        waveSlope(v, m, crest, WAVE_CREST_HEIGHT, 0xCEFFF4BA,
            Mth.lerp(stripFraction, crest, inner), stripEdgeHeight, 0x00FFC04F);
    }

    private static void waveSlope(VertexConsumer v, Matrix4f m, double fromRadius, double fromHeight, int fromColor,
                                  double toRadius, double toHeight, int toColor) {
        double step = (Math.PI * 2.0) / WAVE_SEGMENTS;
        for (int i = 0; i < WAVE_SEGMENTS; i++) {
            double a = i * step, b = (i + 1) * step;
            YangJianVisuals.quad(v, m, polar(a, fromRadius, fromHeight), polar(a, toRadius, toHeight),
                polar(b, toRadius, toHeight), polar(b, fromRadius, fromHeight),
                fromColor, toColor, toColor, fromColor);
        }
    }

    private static Vec3 polar(double angle, double radius, double y) {
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    private static void waveSparks(VertexConsumer v, Matrix4f m, double crest, double age, int seed) {
        int arcs = 28;
        double span = Math.min(.20, .85 / crest);
        for (int i = 0; i < arcs; i++) {
            double angle = i * (Math.PI * 2.0) / arcs + age * .10;
            double pulse = .5 + .5 * Math.sin(i * 4.37 + age * .82);
            Vec3 start = polar(angle, crest, .28);
            Vec3 end = polar(angle + span, crest, WAVE_CREST_HEIGHT);
            YangJianVisuals.bolt(v, m, start, end, .022, .046, age + i * 7, seed + i * 31,
                YangJianVisuals.GOLD, .4 + .5 * pulse, false);
        }
    }
    private static void disk(VertexConsumer v,Matrix4f m,double radius,double y,int color) {
        for(int i=0;i<128;i++) {
            double a=i*Math.PI/64,b=(i+1)*Math.PI/64;
            point(v,m,new Vec3(0,y,0),color);
            point(v,m,new Vec3(Math.cos(a)*radius,y,Math.sin(a)*radius),color);
            Vec3 end=new Vec3(Math.cos(b)*radius,y,Math.sin(b)*radius);
            point(v,m,end,color);point(v,m,end,color);
        }
    }
    private static void ring(VertexConsumer v,Matrix4f m,double radius,double width,double y,int color) {
        double inner=Math.max(0,radius-width),outer=radius+width;
        for(int i=0;i<128;i++) {
            double a=i*Math.PI/64,b=(i+1)*Math.PI/64;
            point(v,m,new Vec3(Math.cos(a)*inner,y,Math.sin(a)*inner),color);
            point(v,m,new Vec3(Math.cos(a)*outer,y,Math.sin(a)*outer),color);
            point(v,m,new Vec3(Math.cos(b)*outer,y,Math.sin(b)*outer),color);
            point(v,m,new Vec3(Math.cos(b)*inner,y,Math.sin(b)*inner),color);
        }
    }
    private static void lightning(VertexConsumer v,Matrix4f m,Vec3 start,Vec3 end,double time,double jitter,int color) {
        int seed=(int)(start.x*113+start.y*37+start.z*81+end.x*179+end.z*23);
        YangJianVisuals.bolt(v,m,start,end,.050,jitter*2,time,seed,
            YangJianVisuals.GOLD,(color>>>24)/255.0,false);
    }
    private static void beam(VertexConsumer v,Matrix4f m,Vec3 from,Vec3 to,double width,int color) {
        Vec3 direction=to.subtract(from).normalize();
        if(direction.lengthSqr()<1E-10)return;
        Vec3 side=direction.cross(Math.abs(direction.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize().scale(width);
        Vec3 up=direction.cross(side).normalize().scale(width);
        for(Vec3 axis:new Vec3[]{side,up}) {
            point(v,m,from.subtract(axis),color);point(v,m,from.add(axis),color);
            point(v,m,to.add(axis),color);point(v,m,to.subtract(axis),color);
        }
    }
    private static int alpha(double value,int rgb) {return (Mth.clamp((int)value,0,255)<<24)|rgb;}
    private static void point(VertexConsumer v,Matrix4f m,Vec3 p,int color) {
        v.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(color).endVertex();
    }
    private YangJianTransitionEffects() {}
}
