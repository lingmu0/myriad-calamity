package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.config.MyriadConfig;
import net.xuwu.myriadcalamity.entity.CelestialChampion;
import net.xuwu.myriadcalamity.entity.CelestialChampionCombat;
import net.xuwu.myriadcalamity.entity.CelestialGestaltEntity;
import net.xuwu.myriadcalamity.entity.CelestialHazardEntity;
import net.xuwu.myriadcalamity.entity.CelestialOrbCorpseEntity;
import net.xuwu.myriadcalamity.entity.CelestialSpikeEntity;
import net.xuwu.myriadcalamity.entity.CelestialTrapEntity;
import net.xuwu.myriadcalamity.world.CelestialLunarPlatform;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Renders Celestial Champion (all 3 v7 Cartoon-MC articulated mesh phases + Phase 3 custom GPU cloud-flame
 * head shader + DST-faithful phase transition spectacle), Moonglass Spikes, Enlightening Meteor Traps,
 * Gestalts (Normal & Greater Guard), Dormant Celestial Orb Corpse, and 3D Lunar Laser/Telegraph Hazards.
 */
public final class CelestialChampionRenderer extends EntityRenderer<CelestialChampion> {
    private static final ResourceLocation TEX_P1 = MyriadCalamity.id("textures/entity/celestial_champion_p1.png");
    private static final ResourceLocation TEX_P2 = MyriadCalamity.id("textures/entity/celestial_champion_p2.png");
    private static final ResourceLocation TEX_P3 = MyriadCalamity.id("textures/entity/celestial_champion_p3.png");
    private static final ResourceLocation TEX_SPIKE = MyriadCalamity.id("textures/entity/celestial_spike.png");
    private static final ResourceLocation TEX_TRAP = MyriadCalamity.id("textures/entity/celestial_trap.png");
    private static final ResourceLocation TEX_GESTALT = MyriadCalamity.id("textures/entity/celestial_gestalt.png");
    private static final ResourceLocation TEX_GESTALT_GUARD = MyriadCalamity.id("textures/entity/celestial_gestalt_guard.png");
    private static final ResourceLocation WHITE_TEX = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    public CelestialChampionRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.6F;
    }

    @Override
    protected float getShadowRadius(CelestialChampion entity) {
        return entity.phase() == CelestialChampionCombat.PHASE_3
            ? 1.6F * CelestialChampionCombat.PHASE_3_SCALE
            : 1.6F;
    }

    @Override
    public ResourceLocation getTextureLocation(CelestialChampion entity) {
        return switch (entity.phase()) {
            case CelestialChampionCombat.PHASE_2 -> TEX_P2;
            case CelestialChampionCombat.PHASE_3 -> TEX_P3;
            default -> TEX_P1;
        };
    }

    @Override
    public void render(CelestialChampion entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        int phase = entity.phase();
        int state = entity.actionState();
        float clockTicks = entity.tickCount + partialTick;
        // Authoritative client-clock monotonic action age (worldTick - stateStartTick + partialTick): ZERO network sawtooth stutter!
        float stateAge = entity.actionAge(partialTick);
        int stateTick = Mth.floor(stateAge);

        String modelId = switch (phase) {
            case CelestialChampionCombat.PHASE_2 -> "celestial_champion_p2";
            case CelestialChampionCombat.PHASE_3 -> "celestial_champion_p3";
            default -> "celestial_champion_p1";
        };
        ResourceLocation tex = getTextureLocation(entity);
        boolean moving = entity.isClientMoving();
        String clip = CelestialChampionCombat.animationForState(phase, state, stateTick, moving);

        float clipSeconds;
        if (state == CelestialChampionCombat.STATE_IDLE) {
            clipSeconds = clockTicks / 20.0F;
        } else if (phase == CelestialChampionCombat.PHASE_3
                && state == CelestialChampionCombat.STATE_P3_TRI_BEAM
                && stateAge >= CelestialChampionCombat.P3_BEAM_CHARGE_TICKS) {
            clipSeconds = Math.max(0.0F, stateAge - CelestialChampionCombat.P3_BEAM_CHARGE_TICKS) / 20.0F;
        } else {
            clipSeconds = stateAge / 20.0F;
        }

        // Smooth cross-fade duration: instant start on phase-swap emergence so new bone tree starts crisp at t=0,
        // silky quintic cross-fade on all intra-phase transitions (`spawn -> idle`, `beam_charge -> beam_fire`, etc.)!
        float blendTicks;
        if (state == CelestialChampionCombat.STATE_TRANSITION_EMERGE || state == CelestialChampionCombat.STATE_SPAWN) {
            blendTicks = 0.0F;
        } else if (state == CelestialChampionCombat.STATE_IDLE) {
            blendTicks = 7.0F;
        } else if (state == CelestialChampionCombat.STATE_TRANSITION || state == CelestialChampionCombat.STATE_DEATH) {
            blendTicks = 4.5F;
        } else {
            blendTicks = 4.0F;
        }

        float bodyYaw = entity.renderYaw(partialTick);
        int overlay = OverlayTexture.pack(0, entity.hurtTime > 0);
        int renderLight = phase == CelestialChampionCombat.PHASE_3
            ? Math.max(packedLight, LightTexture.pack(13, 13))
            : Math.max(packedLight, LightTexture.pack(10, 10));

        // Subtle fracture shudder during outgoing shell rupture (`STATE_TRANSITION`)
        poseStack.pushPose();
        if (state == CelestialChampionCombat.STATE_TRANSITION) {
            int breakDur = phase == CelestialChampionCombat.PHASE_1
                ? CelestialChampionCombat.P1_TO_P2_BREAK_TICKS
                : CelestialChampionCombat.P2_TO_P3_BREAK_TICKS;
            float p = Mth.clamp(stateAge / Math.max(1.0F, breakDur), 0.0F, 1.0F);
            float amp = p * p * 0.11F;
            poseStack.translate(
                Mth.sin(clockTicks * 3.9F) * amp,
                Mth.cos(clockTicks * 5.1F) * amp * 0.45F,
                Mth.sin(clockTicks * 4.7F + 1.3F) * amp
            );
        }

        boolean isPhase3 = (phase == CelestialChampionCombat.PHASE_3);
        float modelScale = isPhase3 ? CelestialChampionCombat.PHASE_3_SCALE : 1.0F;
        String clipKey = state == CelestialChampionCombat.STATE_IDLE
            ? (phase + ":idle:" + clip)
            : (phase + ":" + state + ":" + clip + ":" + entity.stateStartTick());
        Matrix4f headAnchorPose = CelestialMeshModel.get(modelId).render(
            entity, clipKey, clip, clipSeconds, clockTicks, blendTicks,
            poseStack, bodyYaw, modelScale,
            bufferSource, tex, renderLight, overlay, 0xFFFFFFFF,
            false,
            isPhase3 ? "shader_head_preview" : null,
            isPhase3 ? "head_anchor" : null
        );
        poseStack.popPose();

        // Phase 3 In-Game GPU Shader Cloud-Flame Head (mounted directly to animated `head_anchor`)
        if (isPhase3 && headAnchorPose != null) {
            float charge = phase3FlameCharge(state, stateAge);
            float ignition = phase3FlameIgnition(state, stateAge);
            float seed = ((entity.getId() * 37) % 100) / 100.0F;
            CelestialFlameShader.renderHead(headAnchorPose, bufferSource, clockTicks / 20.0F, charge, ignition, seed);
        }

        // DST-Faithful Phase Transition & Death Lunar Spectacle VFX (bridges P1->P2->P3->Orb seamlessly!)
        if (ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
            if (state == CelestialChampionCombat.STATE_TRANSITION) {
                renderPhaseBreakVfx(poseStack, bufferSource, phase, stateAge, clockTicks);
            } else if (state == CelestialChampionCombat.STATE_TRANSITION_EMERGE) {
                renderPhaseEmergeVfx(poseStack, bufferSource, phase, stateAge, clockTicks);
            } else if (state == CelestialChampionCombat.STATE_DEATH) {
                renderPhase3DeathVfx(poseStack, bufferSource, stateAge, clockTicks);
            } else if (phase == CelestialChampionCombat.PHASE_3 && state == CelestialChampionCombat.STATE_P3_GESTALT_STORM) {
                float groundOffY = estimateGroundOffsetY(entity, partialTick);
                Matrix4f savedUlt = new Matrix4f(poseStack.last().pose());
                CelestialFlameShader.submitPostCloud(bufferSource, targetBuf -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(savedUlt);
                    renderPhase3UltimateVfx(ps, targetBuf, stateAge, clockTicks, groundOffY);
                });
            } else if (entity.isShielding()) {
                float pulse = 0.78F + 0.22F * Mth.sin(clockTicks * 0.35F);
                renderRingDisc(poseStack, bufferSource, 2.45F, 0.16F, 0.42F, 0.90F, 0.98F, 0.36F * pulse);
                renderRingDisc(poseStack, bufferSource, 2.15F, 1.35F, 0.52F, 0.94F, 1.0F, 0.22F * pulse);
            }
            if (entity.isBarrierActive() && state != CelestialChampionCombat.STATE_DEATH) {
                BlockPos bp = entity.barrierPos();
                double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
                double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
                double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
                float offX = (float) (bp.getX() + 0.5D - ex);
                float offY = (float) (bp.getY() + 1.0D - ey);
                float offZ = (float) (bp.getZ() + 0.5D - ez);
                Matrix4f savedBarrier = new Matrix4f(poseStack.last().pose()).translate(offX, offY, offZ);
                var player = Minecraft.getInstance().player;
                float pxRel = player != null ? (float) (player.getX() - (bp.getX() + 0.5D)) : 0.0F;
                float pzRel = player != null ? (float) (player.getZ() - (bp.getZ() + 0.5D)) : 0.0F;
                CelestialFlameShader.submitPostCloud(bufferSource, targetBuf -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(savedBarrier);
                    renderLunarArenaBarrier(ps, targetBuf, clockTicks, pxRel, pzRel);
                });
            }
        }
    }

    private static float phase3FlameCharge(int state, float stateAge) {
        return switch (state) {
            case CelestialChampionCombat.STATE_P3_TRI_BEAM ->
                stateAge < CelestialChampionCombat.P3_BEAM_CHARGE_TICKS
                    ? Mth.clamp(stateAge / CelestialChampionCombat.P3_BEAM_CHARGE_TICKS, 0.15F, 1.0F)
                    : 1.0F;
            case CelestialChampionCombat.STATE_P3_TRI_SWEEP -> 0.92F;
            case CelestialChampionCombat.STATE_P3_TRAPS -> 0.80F;
            case CelestialChampionCombat.STATE_P3_GESTALT_STORM ->
                stateAge >= CelestialChampionCombat.P3_STORM_SUPERNOVA_START
                    ? 1.0F
                    : Mth.clamp(0.84F + 0.16F * (stateAge / (float) CelestialChampionCombat.P3_STORM_ASCEND_END), 0.84F, 1.0F);
            case CelestialChampionCombat.STATE_P3_STAB -> 0.45F;
            case CelestialChampionCombat.STATE_DEATH -> 1.0F;
            case CelestialChampionCombat.STATE_TRANSITION_EMERGE -> 0.65F;
            default -> 0.08F;
        };
    }

    private static float phase3FlameIgnition(int state, float stateAge) {
        if (state == CelestialChampionCombat.STATE_TRANSITION_EMERGE) {
            float p = Mth.clamp(stateAge / (float) CelestialChampionCombat.P2_TO_P3_EMERGE_TICKS, 0.0F, 1.0F);
            // Ignites smoothly from a tiny newborn spark -> bright overshoot flare -> settles at 1.0!
            float ramp = p * p * (3.0F - 2.0F * p);
            float overshoot = Mth.sin(p * Mth.PI) * 0.18F;
            return Mth.clamp(0.08F + ramp * 0.92F + overshoot, 0.0F, 1.25F);
        }
        if (state == CelestialChampionCombat.STATE_P3_GESTALT_STORM) {
            if (stateAge < CelestialChampionCombat.P3_STORM_ASCEND_END) {
                float u = Mth.clamp(stateAge / (float) CelestialChampionCombat.P3_STORM_ASCEND_END, 0.0F, 1.0F);
                return 1.0F + 0.18F * u;
            }
            if (stateAge < CelestialChampionCombat.P3_STORM_SUPERNOVA_START) {
                return 1.18F + 0.06F * Mth.sin(stateAge * 0.42F);
            }
            if (stateAge < CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE) {
                float u = Mth.clamp((stateAge - CelestialChampionCombat.P3_STORM_SUPERNOVA_START)
                    / (float) (CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE - CelestialChampionCombat.P3_STORM_SUPERNOVA_START), 0.0F, 1.0F);
                return 1.18F + 0.36F * (u * u);
            }
            float cool = Mth.clamp((stateAge - CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE) / 16.0F, 0.0F, 1.0F);
            return Mth.lerp(cool, 1.54F, 1.0F);
        }
        if (state == CelestialChampionCombat.STATE_DEATH) {
            float p = Mth.clamp(stateAge / (float) CelestialChampionCombat.P3_DEATH_TICKS, 0.0F, 1.0F);
            if (p < 0.68F) {
                return 1.0F + 0.34F * (p / 0.68F);
            }
            float collapse = (p - 0.68F) / 0.32F;
            return Math.max(0.0F, 1.34F * (1.0F - collapse * collapse));
        }
        return 1.0F;
    }

    private static void renderPhaseBreakVfx(PoseStack pose, MultiBufferSource buf, int outgoingPhase,
                                            float stateAge, float clockTicks) {
        int dur = outgoingPhase == CelestialChampionCombat.PHASE_1
            ? CelestialChampionCombat.P1_TO_P2_BREAK_TICKS
            : CelestialChampionCombat.P2_TO_P3_BREAK_TICKS;
        float p = Mth.clamp(stateAge / Math.max(1.0F, dur), 0.0F, 1.0F);
        float p2 = p * p;

        // Rising internal white-cyan core flash that climaxes cleanly right as the model swaps!
        float centerY = (outgoingPhase == CelestialChampionCombat.PHASE_1 ? 1.9F : 2.3F) + p * 0.85F;
        float flashRadius = 0.55F + p2 * (outgoingPhase == CelestialChampionCombat.PHASE_1 ? 2.15F : 2.55F);
        renderBillboardGlow(pose, buf, 0.0F, centerY, 0.0F, flashRadius, 0.72F, 0.97F, 1.0F, 0.20F + p2 * 0.68F);
        renderBillboardGlow(pose, buf, 0.0F, centerY, 0.0F, flashRadius * 0.56F, 1.0F, 1.0F, 1.0F, 0.25F + p2 * 0.72F);

        // Twin rising lunar fracture rings
        float ringR = 1.6F + p * 2.8F;
        renderRingDisc(pose, buf, ringR, 0.14F, 0.55F, 0.96F, 1.0F, 0.25F + p * 0.50F);
        renderRingDisc(pose, buf, Math.max(0.6F, 2.8F - p * 1.4F), centerY, 0.80F, 0.98F, 1.0F, 0.18F + p2 * 0.45F);

        // P2 -> P3 vertical lunar ascension shaft
        if (outgoingPhase == CelestialChampionCombat.PHASE_2 && p > 0.25F) {
            float beamP = (p - 0.25F) / 0.75F;
            renderVerticalPillar(pose, buf, 0.8F + beamP * 1.5F, 26.0F, 0.68F, 0.97F, 1.0F, 0.12F + beamP * 0.46F);
        }
    }

    private static void renderPhaseEmergeVfx(PoseStack pose, MultiBufferSource buf, int incomingPhase,
                                             float stateAge, float clockTicks) {
        int dur = incomingPhase == CelestialChampionCombat.PHASE_2
            ? CelestialChampionCombat.P1_TO_P2_EMERGE_TICKS
            : CelestialChampionCombat.P2_TO_P3_EMERGE_TICKS;
        float p = Mth.clamp(stateAge / Math.max(1.0F, dur), 0.0F, 1.0F);

        // Blinding lunar emergence flash smoothly bridging the shatter swap (first 0.9s = 18 ticks)
        float flashFade = 1.0F - Mth.clamp(stateAge / 18.0F, 0.0F, 1.0F);
        if (flashFade > 0.01F) {
            float cy = incomingPhase == CelestialChampionCombat.PHASE_2 ? 2.65F : 3.25F * CelestialChampionCombat.PHASE_3_SCALE;
            float r = (incomingPhase == CelestialChampionCombat.PHASE_2 ? 2.6F : 3.1F * CelestialChampionCombat.PHASE_3_SCALE) * (0.75F + 0.55F * (1.0F - flashFade));
            renderBillboardGlow(pose, buf, 0.0F, cy, 0.0F, r, 0.76F, 0.98F, 1.0F, flashFade * 0.78F);
            renderBillboardGlow(pose, buf, 0.0F, cy, 0.0F, r * 0.58F, 1.0F, 1.0F, 1.0F, flashFade * 0.92F);
        }

        // Expanding lunar shockwave ring radiating out across the arena floor
        float shockP = Mth.clamp(stateAge / 24.0F, 0.0F, 1.0F);
        if (shockP < 1.0F) {
            float shockR = 1.5F + shockP * (incomingPhase == CelestialChampionCombat.PHASE_2 ? 5.8F : 7.4F);
            renderRingDisc(pose, buf, shockR, 0.12F, 0.65F, 0.97F, 1.0F, (1.0F - shockP) * 0.68F);
        }

        // Lingering ascension light shaft as Phase 3's 5 Crown diamonds descend into orbit
        if (incomingPhase == CelestialChampionCombat.PHASE_3 && p < 0.72F) {
            float shaftFade = 1.0F - (p / 0.72F);
            renderVerticalPillar(pose, buf, 1.85F * shaftFade + 0.35F, 26.0F, 0.62F, 0.96F, 1.0F, shaftFade * 0.38F);
        }
    }

    private static void renderPhase3DeathVfx(PoseStack pose, MultiBufferSource buf, float stateAge, float clockTicks) {
        float s = CelestialChampionCombat.PHASE_3_SCALE;
        float p = Mth.clamp(stateAge / (float) CelestialChampionCombat.P3_DEATH_TICKS, 0.0F, 1.0F);
        float cy = (2.8F + Mth.sin(p * Mth.PI) * 1.1F - p * 0.9F) * s;
        if (p < 0.78F) {
            float grow = p / 0.78F;
            renderBillboardGlow(pose, buf, 0.0F, cy, 0.0F, (1.1F + grow * 2.1F) * s, 0.68F, 0.97F, 1.0F, 0.24F + grow * 0.52F);
            renderRingDisc(pose, buf, 4.4F * s * (1.0F - grow * 0.65F), 0.16F, 0.62F, 0.96F, 1.0F, 0.45F);
        } else {
            // Final brilliant white collapse flash right as the Dormant Celestial Orb spawns!
            float tail = (p - 0.78F) / 0.22F;
            float burst = Mth.sin(tail * Mth.PI);
            renderBillboardGlow(pose, buf, 0.0F, Math.max(1.4F, cy), 0.0F, (1.8F + burst * 2.4F) * s, 1.0F, 1.0F, 1.0F, 0.45F + burst * 0.55F);
        }
    }

    private static float estimateGroundOffsetY(CelestialChampion entity, float partialTick) {
        double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
        double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
        double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
        int bx = Mth.floor(ex);
        int bz = Mth.floor(ez);
        int startY = Mth.floor(ey);
        var lvl = entity.level();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = startY; y >= startY - 9; y--) {
            cursor.set(bx, y, bz);
            if (!lvl.getBlockState(cursor).getCollisionShape(lvl, cursor).isEmpty()) {
                return (float) ((y + 1.0D) - ey);
            }
        }
        return -3.85F;
    }

    /**
     * Phase 3 Ultimate — Celestial Ascension Supernova Post-Cloud Spectacle:
     *   1) Giant rotating 18-block Celestial Star-Chart Hexagram Magic Array & perimeter light runes on the arena floor
     *   2) Towering 56-block Ascension Sky-Column with 4 surging shock rings
     *   3) 3 tilted gyroscopic orbital starlight halo rings tightening & accelerating during Supernova convergence
     *   4) Blinding Supernova starburst flash + dual expanding 3D shock rings at t = 204!
     */
    private static void renderPhase3UltimateVfx(PoseStack pose, MultiBufferSource buf,
                                                float stateAge, float clockTicks, float groundOffY) {
        float s = CelestialChampionCombat.PHASE_3_SCALE;
        float headY = 3.45F * s;
        float floorY = groundOffY + 0.09F;
        float ascendEnd = CelestialChampionCombat.P3_STORM_ASCEND_END;
        float novaStart = CelestialChampionCombat.P3_STORM_SUPERNOVA_START;
        float novaBlast = CelestialChampionCombat.P3_STORM_SUPERNOVA_DETONATE;

        float appear = Mth.clamp(stateAge / 18.0F, 0.0F, 1.0F);
        float appearEase = 1.0F - (1.0F - appear) * (1.0F - appear);
        float endFade = stateAge <= novaBlast ? 1.0F : 1.0F - Mth.clamp((stateAge - novaBlast) / 16.0F, 0.0F, 1.0F);
        float intensity = appear * endFade;
        if (intensity <= 0.01F) return;

        float novaCharge = (stateAge >= novaStart && stateAge < novaBlast)
            ? Mth.clamp((stateAge - novaStart) / Math.max(1.0F, novaBlast - novaStart), 0.0F, 1.0F)
            : 0.0F;
        float novaPost = stateAge >= novaBlast
            ? Mth.clamp((stateAge - novaBlast) / 16.0F, 0.0F, 1.0F)
            : -1.0F;

        float pulse = 0.84F + 0.16F * Mth.sin(clockTicks * 0.28F);
        float boost = 1.0F + 0.45F * novaCharge;

        // 1. Giant Rotating Celestial Star-Chart Hexagram Magic Array on the arena floor
        float maxR = (float) CelestialChampionCombat.P3_STORM_RADIUS;
        float arrayR = maxR * (0.30F + 0.70F * appearEase);
        float innerR = arrayR * 0.945F;
        float midHexR = arrayR * 0.50F;

        renderThinRingDisc(pose, buf, arrayR, 0.42F, floorY, 0.46F, 0.96F, 1.0F, (0.58F + 0.26F * novaCharge) * intensity * pulse);
        renderThinRingDisc(pose, buf, innerR, 0.24F, floorY + 0.01F, 0.86F, 1.0F, 1.0F, (0.52F + 0.30F * novaCharge) * intensity);
        renderThinRingDisc(pose, buf, midHexR, 0.26F, floorY + 0.01F, 0.52F, 0.96F, 1.0F, 0.46F * intensity * boost);

        // Two counter-rotating equilateral triangles forming the Celestial Hexagram Star
        float spinRate = 0.013F + 0.032F * novaCharge * novaCharge;
        float triA = stateAge * spinRate;
        float triB = -stateAge * spinRate + (Mth.PI / 3.0F);
        float chordW = 0.26F + 0.14F * novaCharge;
        float chordAlpha = (0.48F + 0.34F * novaCharge) * intensity;
        for (int i = 0; i < 3; i++) {
            float a0 = triA + i * (Mth.TWO_PI / 3.0F);
            float a1 = triA + ((i + 1) % 3) * (Mth.TWO_PI / 3.0F);
            renderFloorChord(pose, buf, Mth.cos(a0) * innerR, Mth.sin(a0) * innerR,
                Mth.cos(a1) * innerR, Mth.sin(a1) * innerR, floorY + 0.02F, chordW, 0.62F, 0.97F, 1.0F, chordAlpha);

            float b0 = triB + i * (Mth.TWO_PI / 3.0F);
            float b1 = triB + ((i + 1) % 3) * (Mth.TWO_PI / 3.0F);
            renderFloorChord(pose, buf, Mth.cos(b0) * innerR, Mth.sin(b0) * innerR,
                Mth.cos(b1) * innerR, Mth.sin(b1) * innerR, floorY + 0.025F, chordW, 0.86F, 1.0F, 1.0F, chordAlpha * 0.92F);
        }

        // Inner rotating hexagon + 6 radial star-spokes connecting to the outer ring
        float hexRot = -stateAge * 0.021F;
        for (int i = 0; i < 6; i++) {
            float h0 = hexRot + i * (Mth.TWO_PI / 6.0F);
            float h1 = hexRot + ((i + 1) % 6) * (Mth.TWO_PI / 6.0F);
            float hx0 = Mth.cos(h0) * midHexR, hz0 = Mth.sin(h0) * midHexR;
            float hx1 = Mth.cos(h1) * midHexR, hz1 = Mth.sin(h1) * midHexR;
            renderFloorChord(pose, buf, hx0, hz0, hx1, hz1, floorY + 0.02F, 0.19F, 0.72F, 0.99F, 1.0F, 0.44F * intensity * boost);
            renderFloorChord(pose, buf, hx0, hz0, Mth.cos(h0) * innerR, Mth.sin(h0) * innerR,
                floorY + 0.018F, 0.16F, 0.45F, 0.94F, 1.0F, 0.34F * intensity * boost);
        }

        // Inner Sanctuary Repulse Ring (R = 4.2, pulses crisply on the 20-tick repulse beat!)
        float sancR = (float) CelestialChampionCombat.P3_STORM_SANCTUARY_RADIUS;
        float sancBeat = 1.0F - (((Math.max(0.0F, stateAge - ascendEnd)) % 20.0F) / 20.0F);
        renderSolidLunarHaloDisc(pose, buf, sancR, floorY - 0.01F, (0.28F + 0.32F * sancBeat * sancBeat) * intensity);
        renderThinRingDisc(pose, buf, sancR, 0.28F, floorY + 0.03F, 0.78F, 1.0F, 1.0F, (0.48F + 0.40F * sancBeat) * intensity);

        // 12 vertical luminous perimeter light-pillars standing softly around the 18-block rim
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        float runeH = (2.8F + 2.4F * novaCharge) * intensity;
        for (int i = 0; i < 12; i++) {
            float ang = triA * 0.5F + i * (Mth.TWO_PI / 12.0F);
            float rx = Mth.cos(ang) * arrayR, rz = Mth.sin(ang) * arrayR;
            float tx = -Mth.sin(ang) * 0.22F, tz = Mth.cos(ang) * 0.22F;
            float aBot = (0.36F + 0.30F * novaCharge) * intensity * pulse;
            quadGradient(vc, m,
                rx - tx, floorY, rz - tz, 0.54F, 0.96F, 1.0F, aBot,
                rx + tx, floorY, rz + tz, 0.54F, 0.96F, 1.0F, aBot,
                rx + tx, floorY + runeH, rz + tz, 0.88F, 1.0F, 1.0F, 0.0F,
                rx - tx, floorY + runeH, rz - tz, 0.88F, 1.0F, 1.0F, 0.0F);
        }

        // 2. Towering 56-block Ascension Celestial Sky-Column + 4 surging upward shock rings
        float pillarGrow = Mth.clamp(stateAge / 12.0F, 0.0F, 1.0F);
        float pillarTop = floorY + 56.0F * (1.0F - (1.0F - pillarGrow) * (1.0F - pillarGrow));
        float burstWiden = novaPost >= 0.0F ? (1.0F - novaPost) * 2.6F : 0.0F;
        float colOuterR = (2.25F + 1.35F * novaCharge + burstWiden) * (0.55F + 0.45F * intensity);
        float colCoreR = (0.82F + 0.65F * novaCharge + burstWiden * 0.48F) * (0.55F + 0.45F * intensity);
        renderVerticalPillarRange(pose, buf, colOuterR, floorY, pillarTop, 0.36F, 0.94F, 1.0F, (0.42F + 0.28F * novaCharge) * intensity);
        renderVerticalPillarRange(pose, buf, colCoreR, floorY, pillarTop, 0.95F, 1.0F, 1.0F, (0.68F + 0.26F * novaCharge) * intensity);

        for (int i = 0; i < 4; i++) {
            float ringP = ((stateAge * (0.045F + 0.055F * novaCharge)) + i * 0.25F) % 1.0F;
            float ringY = floorY + ringP * (pillarTop - floorY);
            float ringR = colOuterR * (1.35F + 0.85F * ringP);
            renderThinRingDisc(pose, buf, ringR, 0.32F, ringY, 0.72F, 0.99F, 1.0F, (1.0F - ringP) * 0.62F * intensity);
        }

        // 3. 3 Tilted Gyroscopic Orbital Starlight Halo Rings spinning around Phase 3's Head
        float tighten = 1.0F - 0.34F * novaCharge;
        float gyroSpeed = 1.0F + 2.4F * novaCharge;
        renderTiltedHaloRing(pose, buf, 0.0F, headY, 0.0F, 3.25F * tighten, 0.22F,
            0.48F, clockTicks * 0.095F * gyroSpeed, 0.26F, 0.90F, 1.0F, 1.0F, (0.66F + 0.28F * novaCharge) * intensity);
        renderTiltedHaloRing(pose, buf, 0.0F, headY, 0.0F, 4.40F * tighten, 0.26F,
            -0.74F, -clockTicks * 0.072F * gyroSpeed, 0.56F, 0.50F, 0.96F, 1.0F, (0.58F + 0.28F * novaCharge) * intensity);
        renderTiltedHaloRing(pose, buf, 0.0F, headY, 0.0F, 5.55F * tighten, 0.28F,
            1.12F, clockTicks * 0.052F * gyroSpeed, -0.44F, 0.66F, 0.98F, 0.96F, (0.48F + 0.30F * novaCharge) * intensity);

        // Radiant head corona flare (swells dramatically during Act 3 Supernova convergence!)
        float coronaR = (2.15F + 2.95F * novaCharge * novaCharge) * s * 0.72F;
        renderRadialGlowBillboard(pose, buf, 0.0F, headY, 0.0F, coronaR, 0.56F, 0.97F, 1.0F, (0.52F + 0.42F * novaCharge) * intensity);
        if (novaCharge > 0.02F) {
            renderBillboardGlow(pose, buf, 0.0F, headY, 0.0F, coronaR * 0.44F, 1.0F, 1.0F, 1.0F, 0.85F * novaCharge);
            // Inward-collapsing horizon ring signaling imminent detonation!
            float snapR = Mth.lerp(novaCharge * novaCharge, 12.5F, 1.2F);
            renderThinRingDisc(pose, buf, snapR, 0.45F, headY, 0.92F, 1.0F, 1.0F, 0.75F * novaCharge);
        }

        // 4. SUPERNOVA DETONATION CLIMAX (t = 204..220): blinding starburst + dual expanding 3D shockwave rings!
        if (novaPost >= 0.0F) {
            float burstFade = 1.0F - novaPost * novaPost;
            float blastR = Mth.lerp(1.0F - (1.0F - novaPost) * (1.0F - novaPost), 2.4F, 11.8F);
            renderRadialGlowBillboard(pose, buf, 0.0F, headY, 0.0F, blastR, 0.68F, 0.98F, 1.0F, 0.95F * burstFade);
            renderBillboardGlow(pose, buf, 0.0F, headY, 0.0F, blastR * 0.54F, 1.0F, 1.0F, 1.0F, 0.98F * burstFade);

            float novaRingR = Mth.lerp(1.0F - (1.0F - novaPost) * (1.0F - novaPost), 2.2F, maxR + 2.5F);
            renderThinRingDisc(pose, buf, novaRingR, 0.95F * burstFade + 0.2F, headY, 0.92F, 1.0F, 1.0F, 0.88F * burstFade);
            renderTiltedHaloRing(pose, buf, 0.0F, headY, 0.0F, novaRingR * 0.82F, 0.68F * burstFade + 0.16F,
                0.78F, clockTicks * 0.14F, -0.52F, 0.64F, 0.98F, 1.0F, 0.76F * burstFade);
        }
    }

    // ==================== DERIVATIVE ENTITY RENDERERS (ALL V7 CARTOON-MC MESHES) ====================

    public static final class SpikeRenderer extends EntityRenderer<CelestialSpikeEntity> {
        public SpikeRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.65F; }
        @Override public ResourceLocation getTextureLocation(CelestialSpikeEntity e) { return TEX_SPIKE; }
        @Override
        public void render(CelestialSpikeEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
            String clip = e.isBreaking() ? "break" : (e.tickCount < 8 ? "emerge" : "idle");
            float seconds = e.isBreaking() ? (e.breakTicks() + partial) / 20.0F : (e.tickCount + partial) / 20.0F;
            CelestialMeshModel.get("celestial_spike").render(
                e, clip, clip, seconds, e.tickCount + partial, clip.equals("idle") ? 3.0F : 0.0F,
                pose, e.getYRot(), 1.0F, buf, TEX_SPIKE,
                Math.max(light, LightTexture.pack(10, 10)), OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                false, null, null);
            super.render(e, yaw, partial, pose, buf, light);
        }
    }

    public static final class TrapRenderer extends EntityRenderer<CelestialTrapEntity> {
        public TrapRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.55F; }
        @Override public ResourceLocation getTextureLocation(CelestialTrapEntity e) { return TEX_TRAP; }
        @Override
        public void render(CelestialTrapEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
            float age = e.clientAge(partial);
            int tele = e.telegraphTicks();
            int fall = e.fallTicks();
            float dropH = e.dropHeight();
            boolean landed = e.isLanded();

            if (!landed) {
                float dropY = CelestialTrapEntity.dropOffsetY(age, tele, fall, dropH);
                boolean inBeamTelegraph = age < tele;
                // 1. Always render per-trap vertical lunar sky-beam telegraph & impact flare (post-cloud!)
                if (ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
                    Matrix4f saved = new Matrix4f(pose.last().pose());
                    CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                        PoseStack ps = new PoseStack();
                        ps.last().pose().set(saved);
                        renderTrapDropSkyBeam(ps, targetBuf, age, tele, fall, dropY, dropH);
                    });
                }
                // 2. Render crystal trap plunging smoothly at 120+ FPS during [tele, tele + fall)
                if (!inBeamTelegraph) {
                    float fallU = Mth.clamp((age - tele) / Math.max(1.0F, (float) fall), 0.0F, 1.0F);
                    pose.pushPose();
                    pose.translate(0.0F, dropY, 0.0F);
                    // Subtle dynamic velocity stretch during rapid meteor plunge
                    float stretchY = 1.0F + 0.32F * (1.0F - fallU * 0.65F);
                    float pinchXZ = 1.0F / Mth.sqrt(stretchY);
                    pose.scale(pinchXZ, stretchY, pinchXZ);
                    CelestialMeshModel.get("celestial_trap").render(
                        e, "idle", "idle", age / 20.0F, age, 0.0F,
                        pose, e.getYRot() + age * 14.0F, 1.0F, buf, TEX_TRAP,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                        false, null, null);
                    pose.popPose();
                }
                super.render(e, yaw, partial, pose, buf, light);
                return;
            }

            String clip = e.isPulsing() ? "pulse" : "idle";
            float seconds = age / 20.0F;
            CelestialMeshModel.get("celestial_trap").render(
                e, clip, clip, seconds, age, 4.0F,
                pose, e.getYRot(), 1.0F, buf, TEX_TRAP,
                Math.max(light, LightTexture.pack(12, 12)), OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                false, null, null);
            if (ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
                float r = (float) CelestialTrapEntity.PULSE_RADIUS;
                if (e.isPulsing()) {
                    // Authentic DST filled glowing lunar-jade circular halo + expanding pulse wave (matches Figure 2!)
                    float wave = 0.72F + 0.28F * Mth.sin(age * 0.42F);
                    renderSolidLunarHaloDisc(pose, buf, r, 0.06F, 0.68F * wave);
                    float rippleP = (age * 0.085F) % 1.0F;
                    float rippleR = Mth.lerp(rippleP, 0.45F, r);
                    renderRingDisc(pose, buf, rippleR, 0.085F, 0.78F, 0.99F, 0.96F, (1.0F - rippleP) * 0.48F);
                } else {
                    // Subtle resting solid jade-mint lunar aura showing the active trap field softly on the floor
                    float breathe = 0.22F + 0.06F * Mth.sin(age * 0.14F);
                    renderSolidLunarHaloDisc(pose, buf, r, 0.055F, breathe);
                }
            }
            super.render(e, yaw, partial, pose, buf, light);
        }
    }

    /** Miniature 3D Blockbench Gestalt & Greater Gestalt Guard renderer with smooth 120-FPS lunge & subtle wake. */
    public static final class GestaltRenderer extends EntityRenderer<CelestialGestaltEntity> {
        public GestaltRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(CelestialGestaltEntity e) {
            return e.isGuardVisual() ? TEX_GESTALT_GUARD : TEX_GESTALT;
        }
        @Override
        public void render(CelestialGestaltEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
            boolean guard = e.isGuardVisual();
            boolean ally = e.variant() == CelestialGestaltEntity.VARIANT_CROWN_ALLY;
            String modelId = guard ? "celestial_gestalt_guard" : "celestial_gestalt";
            ResourceLocation tex = guard ? TEX_GESTALT_GUARD : TEX_GESTALT;
            float scale = e.visualScale();
            float age = e.clientAge(partial);
            int windup = Math.max(2, e.windupTicks());
            boolean lunging = age >= windup;
            float appear = Mth.clamp(age / 3.5F, 0.0F, 1.0F);
            float charge = Mth.clamp(age / (float) windup, 0.0F, 1.0F);
            float renderScale = scale * (0.55F + 0.45F * appear);
            float bodyYaw = Mth.rotLerp(partial, e.yRotO, e.getYRot());

            pose.pushPose();
            pose.translate(0.0F, 0.22F + Mth.sin(age * 0.34F + e.getId()) * 0.05F, 0.0F);
            CelestialMeshModel.get(modelId).render(
                e, "fly", "fly", age / 20.0F, age, 2.0F,
                pose, bodyYaw, renderScale,
                buf, tex, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xDDF4FFFF,
                true, null, null);
            pose.popPose();

            if (ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
                Vec3 dashDir = e.syncedDashDir();
                double interpX = Mth.lerp(partial, e.xo, e.getX());
                double interpY = Mth.lerp(partial, e.yo, e.getY());
                double interpZ = Mth.lerp(partial, e.zo, e.getZ());
                int tCount = e.trailCount();
                float[][] localTrail = new float[tCount][3];
                for (int i = 0; i < tCount; i++) {
                    Vec3 pt = e.trailPoint(i);
                    localTrail[i][0] = (float) (pt.x - interpX);
                    localTrail[i][1] = (float) (pt.y - interpY);
                    localTrail[i][2] = (float) (pt.z - interpZ);
                }
                Matrix4f saved = new Matrix4f(pose.last().pose());
                int id = e.getId();
                CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(saved);
                    renderMiniGestaltAuraAndTrail(ps, targetBuf, guard, ally, scale, age, windup, id, dashDir, localTrail, lunging, appear, charge);
                });
            }
            super.render(e, yaw, partial, pose, buf, light);
        }
    }

    public static final class OrbCorpseRenderer extends EntityRenderer<CelestialOrbCorpseEntity> {
        public OrbCorpseRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.85F; }
        @Override public ResourceLocation getTextureLocation(CelestialOrbCorpseEntity e) { return TEX_TRAP; }
        @Override
        public void render(CelestialOrbCorpseEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
            float t = (e.tickCount + partial) / 20.0F;
            CelestialMeshModel.get("celestial_trap").render(
                null, "pulse", "pulse", t, e.tickCount + partial, 0.0F,
                pose, 0.0F, 1.35F, buf, TEX_TRAP,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                false, null, null);
            if (ShaderPackSupport.pass() != ShaderPackSupport.Pass.SHADOW) {
                renderRingDisc(pose, buf, 1.65F, 0.08F, 0.55F, 0.95F, 1.0F, 0.35F);
            }
            super.render(e, yaw, partial, pose, buf, light);
        }
    }

    public static final class HazardRenderer extends EntityRenderer<CelestialHazardEntity> {
        public HazardRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(CelestialHazardEntity e) { return WHITE_TEX; }

        @Override
        public void render(CelestialHazardEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
            if (ShaderPackSupport.pass() == ShaderPackSupport.Pass.SHADOW) {
                super.render(e, yaw, partial, pose, buf, light);
                return;
            }
            int k = e.kind();
            float a = e.paramA();
            float b = e.paramB();
            float age = e.tickCount + partial;
            int stage = e.blastStage();
            boolean showIndicators = MyriadConfig.showCelestialAttackIndicators();

            if (k == CelestialHazardEntity.KIND_CIRCLE_RING) {
                if (e.isIndicator() && !showIndicators) {
                    super.render(e, yaw, partial, pose, buf, light);
                    return;
                }
                float pulse = 0.65F + 0.35F * Mth.sin(age * 0.35F);
                renderRingDisc(pose, buf, a, 0.07F, 0.35F, 0.88F, 0.98F, 0.32F * pulse);
            } else if (k == CelestialHazardEntity.KIND_ROLL_LANE) {
                if (showIndicators) {
                    renderBeamStrip(pose, buf, a, 3.2F, b, 0.08F, 0.32F, 0.82F, 1.0F, 0.34F);
                }
            } else if (k == CelestialHazardEntity.KIND_SKY_PILLAR) {
                float total = Math.max(1.0F, e.totalTicks());
                float startY = e.sourceRelY();
                boolean upwardShoot = b > 0.5F;
                Matrix4f saved = new Matrix4f(pose.last().pose());
                CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(saved);
                    if (upwardShoot) {
                        renderUpwardBossSkyPillar(ps, targetBuf, a, startY, age, total);
                    } else {
                        float fade = 1.0F - Mth.clamp(age / total, 0.0F, 1.0F);
                        renderVerticalPillar(ps, targetBuf, a * (0.72F + 0.32F * fade), 36.0F, 0.38F, 0.93F, 1.0F, 0.58F * fade);
                        renderVerticalPillar(ps, targetBuf, a * 0.40F * (0.72F + 0.32F * fade), 36.0F, 0.95F, 1.0F, 1.0F, 0.82F * fade);
                    }
                });
            } else if (k == CelestialHazardEntity.KIND_SEISMIC_WAVE) {
                Matrix4f saved = new Matrix4f(pose.last().pose());
                int total = e.totalTicks();
                CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(saved);
                    renderSeismicEarthquakeWave(ps, targetBuf, a, age, total);
                });
            } else if (k == CelestialHazardEntity.KIND_LUNAR_SMITE) {
                Matrix4f saved = new Matrix4f(pose.last().pose());
                int warn = e.warnTicks();
                int total = e.totalTicks();
                CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                    PoseStack ps = new PoseStack();
                    ps.last().pose().set(saved);
                    renderLunarSmiteVfx(ps, targetBuf, a, age, warn, total, stage);
                });
            } else if (k == CelestialHazardEntity.KIND_LASER_BEAM) {
                float headY = e.sourceRelY();
                int warn = e.warnTicks();
                Matrix4f saved = new Matrix4f(pose.last().pose());
                if (stage == 0) {
                    if (showIndicators) {
                        renderBeamStrip(pose, buf, a, 0.75F, b, 0.12F, 0.35F, 0.88F, 1.0F, 0.38F);
                    }
                    // Diegetic charging sightline ray from Phase 3's head so multi-ray Cross & Hexagram Novas read clearly!
                    CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                        PoseStack ps = new PoseStack();
                        ps.last().pose().set(saved);
                        renderChargingLaserSightline(ps, targetBuf, a, b, headY, age, warn);
                    });
                } else {
                    CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                        PoseStack ps = new PoseStack();
                        ps.last().pose().set(saved);
                        renderActiveLaserBeam(ps, targetBuf, a, b, headY, stage, age, warn);
                    });
                }
            } else if (k == CelestialHazardEntity.KIND_LASER_ARC) {
                if (stage == 0) {
                    if (showIndicators) {
                        renderArcRibbon(pose, buf, a, 0.85F, b, (float) CelestialChampionCombat.SWEEP_ARC_RAD, 0.12F, 0.35F, 0.88F, 1.0F, 0.36F);
                    }
                } else {
                    float headY = e.sourceRelY();
                    int warn = e.warnTicks();
                    Matrix4f saved = new Matrix4f(pose.last().pose());
                    CelestialFlameShader.submitPostCloud(buf, targetBuf -> {
                        PoseStack ps = new PoseStack();
                        ps.last().pose().set(saved);
                        renderActiveLaserArc(ps, targetBuf, a, b, headY, stage, age, warn);
                    });
                }
            }
            super.render(e, yaw, partial, pose, buf, light);
        }
    }

    // ==================== SHADER-SAFE 3D QUAD & BILLBOARD VFX HELPERS ====================

    private static void renderBillboardGlow(PoseStack pose, MultiBufferSource buf, float x, float y, float z,
                                            float radius, float r, float g, float b, float a) {
        if (a <= 0.01F || radius <= 0.01F) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Quaternionf camRot = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(camRot);
        Matrix4f m = pose.last().pose();
        int segs = 16;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            quad(vc, m,
                0, 0, 0,
                Mth.cos(a0) * radius, Mth.sin(a0) * radius, 0,
                Mth.cos(a1) * radius, Mth.sin(a1) * radius, 0,
                0, 0, 0,
                r, g, b, a);
        }
        pose.popPose();
    }

    private static void renderRingDisc(PoseStack pose, MultiBufferSource buf, float radius, float y,
                                       float r, float g, float b, float a) {
        renderThinRingDisc(pose, buf, radius, Math.min(0.65F, radius * 0.22F), y, r, g, b, a);
    }

    private static void renderThinRingDisc(PoseStack pose, MultiBufferSource buf, float radius, float thickness, float y,
                                           float r, float g, float b, float a) {
        if (a <= 0.01F || radius <= 0.05F) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = radius > 10.0F ? 48 : 32;
        float inner = Math.max(0.05F, radius - thickness);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(vc, m, c0 * inner, y, s0 * inner, c0 * radius, y, s0 * radius,
                        c1 * radius, y, s1 * radius, c1 * inner, y, s1 * inner, r, g, b, a);
        }
    }

    /** Crisp glowing beam chord connecting two floor points (used by Phase 3 Ultimate Star-Chart Hexagram). */
    private static void renderFloorChord(PoseStack pose, MultiBufferSource buf,
                                         float x0, float z0, float x1, float z1, float y, float halfW,
                                         float r, float g, float b, float a) {
        if (a <= 0.01F) return;
        float dx = x1 - x0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4F) return;
        float rx = (-dz / len) * halfW;
        float rz = (dx / len) * halfW;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        quad(vc, m,
            x0 - rx, y, z0 - rz,
            x0 + rx, y, z0 + rz,
            x1 + rx, y, z1 + rz,
            x1 - rx, y, z1 - rz,
            r, g, b, a);
    }

    /** 3D tilted gyroscopic luminous halo ring orbiting around Phase 3's cloud-flame head during Ultimate. */
    private static void renderTiltedHaloRing(PoseStack pose, MultiBufferSource buf,
                                             float cx, float cy, float cz, float radius, float thickness,
                                             float rotX, float rotY, float rotZ,
                                             float r, float g, float b, float a) {
        if (a <= 0.01F || radius <= 0.1F) return;
        pose.pushPose();
        pose.translate(cx, cy, cz);
        pose.mulPose(new Quaternionf().rotationYXZ(rotY, rotX, rotZ));
        renderThinRingDisc(pose, buf, radius, thickness, 0.0F, r, g, b, a);
        pose.popPose();
    }

    /** Diegetic thin converging sightline beam during laser lock-on (makes multi-ray Cross & Hexagram Novas unmistakable). */
    private static void renderChargingLaserSightline(PoseStack pose, MultiBufferSource buf, float length, float yawRad,
                                                     float headY, float age, int warnTicks) {
        float p = Mth.clamp(age / Math.max(1.0F, (float) warnTicks), 0.0F, 1.0F);
        float fx = -Mth.sin(yawRad), fz = Mth.cos(yawRad);
        float pulse = 0.72F + 0.28F * Mth.sin(age * 2.2F);
        float alpha = (0.24F + 0.56F * p * p) * pulse;
        float halfW = Mth.lerp(p, 0.22F, 0.07F);
        renderVolumetricRay(pose, buf, 0.0F, headY, 0.0F, fx * length, 0.22F, fz * length,
            halfW, 0.62F, 0.97F, 1.0F, alpha);
        renderBeamStrip(pose, buf, length, Mth.lerp(p, 0.55F, 0.22F), yawRad, 0.11F,
            0.78F, 0.99F, 1.0F, alpha * 0.85F);
    }

    /** Phase 3 Ultimate targeted falling Lunar Sky-Smite VFX: focusing orbital beam -> blinding pillar blast! */
    private static void renderLunarSmiteVfx(PoseStack pose, MultiBufferSource buf, float radius,
                                            float age, int warnTicks, int totalTicks, int stage) {
        if (stage == 0) {
            float p = Mth.clamp(age / Math.max(1.0F, (float) warnTicks), 0.0F, 1.0F);
            float descendU = Mth.clamp(age / 3.5F, 0.0F, 1.0F);
            float bottomY = Mth.lerp(descendU, 28.0F, 0.06F);
            float focusR = Mth.lerp(p * p, radius * 0.52F, 0.34F);
            float intensity = 0.42F + 0.58F * p;

            renderVerticalPillarRange(pose, buf, focusR, bottomY, 48.0F, 0.38F, 0.95F, 1.0F, 0.48F * intensity);
            renderVerticalPillarRange(pose, buf, focusR * 0.36F, bottomY, 48.0F, 0.98F, 1.0F, 1.0F, 0.84F * intensity);

            // Ground glowing halo + crisp outer hazard ring + converging inner lock-on reticle!
            renderSolidLunarHaloDisc(pose, buf, radius, 0.06F, (0.32F + 0.54F * p) * descendU);
            renderThinRingDisc(pose, buf, radius, 0.24F, 0.085F, 0.68F, 0.98F, 1.0F, (0.52F + 0.42F * p) * descendU);
            float lockR = Mth.lerp(p, radius * 1.15F, 0.32F);
            renderThinRingDisc(pose, buf, lockR, 0.26F, 0.10F, 1.0F, 1.0F, 1.0F, (0.48F + 0.50F * p) * descendU);
        } else {
            float postDur = Math.max(1.0F, totalTicks - warnTicks);
            float u = Mth.clamp((age - warnTicks) / postDur, 0.0F, 1.0F);
            float fade = 1.0F - u * u;
            if (fade <= 0.01F) return;

            // Blinding orbital lunar smite pillar slamming from sky to ground + impact starburst + expanding wave!
            float outerR = radius * (0.95F - 0.35F * u);
            float coreR = radius * 0.46F * (1.0F - 0.30F * u);
            renderVerticalPillarRange(pose, buf, outerR, 0.05F, 52.0F, 0.42F, 0.95F, 1.0F, 0.82F * fade);
            renderVerticalPillarRange(pose, buf, coreR, 0.05F, 52.0F, 1.0F, 1.0F, 1.0F, 0.98F * fade);
            renderRadialGlowBillboard(pose, buf, 0.0F, 1.2F, 0.0F, radius * (1.45F + 0.85F * u), 0.72F, 0.99F, 1.0F, 0.92F * fade);
            renderBillboardGlow(pose, buf, 0.0F, 1.2F, 0.0F, radius * 0.72F * fade, 1.0F, 1.0F, 1.0F, 0.96F * fade);

            float waveR = Mth.lerp(1.0F - (1.0F - u) * (1.0F - u), radius * 0.85F, radius * 1.95F);
            renderThinRingDisc(pose, buf, waveR, 0.42F * fade + 0.12F, 0.12F, 0.86F, 1.0F, 1.0F, 0.85F * fade);
        }
    }

    private static void renderBeamStrip(PoseStack pose, MultiBufferSource buf, float length, float width, float yawRad,
                                        float y, float r, float g, float b, float a) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        float fx = -Mth.sin(yawRad), fz = Mth.cos(yawRad);
        float rx = Mth.cos(yawRad) * (width * 0.5F), rz = Mth.sin(yawRad) * (width * 0.5F);
        float ex = fx * length, ez = fz * length;
        quad(vc, m, -rx, y, -rz, rx, y, rz, ex + rx, y, ez + rz, ex - rx, y, ez - rz, r, g, b, a);
    }

    private static void renderBeamWall(PoseStack pose, MultiBufferSource buf, float length, float height, float yawRad,
                                       float r, float g, float b, float a) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        float fx = -Mth.sin(yawRad), fz = Mth.cos(yawRad);
        float ex = fx * length, ez = fz * length;
        quad(vc, m, 0, 0.1F, 0, ex, 0.1F, ez, ex, height, ez, 0, height, 0, r, g, b, a);
        quad(vc, m, ex, 0.1F, ez, 0, 0.1F, 0, 0, height, 0, ex, height, ez, r, g, b, a);
    }

    private static void renderArcRibbon(PoseStack pose, MultiBufferSource buf, float radius, float thickness,
                                        float centerYaw, float arcRad, float y, float r, float g, float b, float a) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = 18;
        float rIn = Math.max(0.5F, radius - thickness * 0.5F);
        float rOut = radius + thickness * 0.5F;
        float start = centerYaw - arcRad * 0.5F;
        for (int i = 0; i < segs; i++) {
            float a0 = start + (arcRad * i) / segs;
            float a1 = start + (arcRad * (i + 1)) / segs;
            float fx0 = -Mth.sin(a0), fz0 = Mth.cos(a0);
            float fx1 = -Mth.sin(a1), fz1 = Mth.cos(a1);
            quad(vc, m, fx0 * rIn, y, fz0 * rIn, fx0 * rOut, y, fz0 * rOut,
                        fx1 * rOut, y, fz1 * rOut, fx1 * rIn, y, fz1 * rIn, r, g, b, a);
        }
    }

    /** Translucent glowing lunar force-field cylinder marking the one-way ("enter freely, cannot exit") arena barrier. */
    private static void renderLunarArenaBarrier(PoseStack pose, MultiBufferSource buf, float clockTicks,
                                                float playerRelX, float playerRelZ) {
        float r = (float) CelestialLunarPlatform.RADIUS;
        float h = (float) CelestialLunarPlatform.BARRIER_HEIGHT;
        float playerDist = Mth.sqrt(playerRelX * playerRelX + playerRelZ * playerRelZ);
        float playerAng = (float) Math.atan2(playerRelZ, playerRelX);
        float proxBoost = 1.0F - Mth.clamp(Math.abs(r - playerDist) / 5.5F, 0.0F, 1.0F);

        // Glowing lunar base anchor ring & upper ceiling crown ring
        float pulse = 0.80F + 0.20F * Mth.sin(clockTicks * 0.10F);
        renderRingDisc(pose, buf, r, 0.08F, 0.45F, 0.94F, 1.0F, (0.42F + 0.26F * proxBoost) * pulse);
        renderRingDisc(pose, buf, r, h, 0.42F, 0.90F, 1.0F, (0.24F + 0.16F * proxBoost) * pulse);

        // Rising scanning lunar energy wave gliding up the cylindrical wall
        float scanY = ((clockTicks * 0.18F) % h);
        renderRingDisc(pose, buf, r, scanY, 0.72F, 0.98F, 1.0F, 0.30F * (1.0F - scanY / h));

        // 48-segment translucent lunar curtain + 16 vertical energy ribs (brightens locally near player!)
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = 48;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            float midA = 0.5F * (a0 + a1);
            float angDiff = Math.abs(Mth.wrapDegrees((midA - playerAng) * Mth.RAD_TO_DEG));
            float localGlow = proxBoost * (1.0F - Mth.clamp(angDiff / 36.0F, 0.0F, 1.0F));

            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r;
            float x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            float botA = (0.14F + 0.24F * localGlow) * pulse;
            float midH = h * 0.42F;
            float midAAlpha = (0.06F + 0.14F * localGlow) * pulse;

            // Lower shimmering curtain
            quadGradient(vc, m,
                x0, 0.08F, z0, 0.42F, 0.93F, 1.0F, botA,
                x1, 0.08F, z1, 0.42F, 0.93F, 1.0F, botA,
                x1, midH, z1, 0.58F, 0.96F, 1.0F, midAAlpha,
                x0, midH, z0, 0.58F, 0.96F, 1.0F, midAAlpha);
            // Upper feathered curtain fading cleanly toward ceiling
            quadGradient(vc, m,
                x0, midH, z0, 0.58F, 0.96F, 1.0F, midAAlpha,
                x1, midH, z1, 0.58F, 0.96F, 1.0F, midAAlpha,
                x1, h, z1, 0.65F, 0.98F, 1.0F, 0.03F + 0.07F * localGlow,
                x0, h, z0, 0.65F, 0.98F, 1.0F, 0.03F + 0.07F * localGlow);

            // Every 3rd segment (16 around the perimeter): crisp vertical lunar barrier rib
            if (i % 3 == 0) {
                float ribW = 0.11F;
                float tx = -Mth.sin(a0) * ribW, tz = Mth.cos(a0) * ribW;
                float ribA = (0.28F + 0.34F * localGlow) * pulse;
                quadGradient(vc, m,
                    x0 - tx, 0.08F, z0 - tz, 0.72F, 0.99F, 1.0F, ribA,
                    x0 + tx, 0.08F, z0 + tz, 0.72F, 0.99F, 1.0F, ribA,
                    x0 + tx, h, z0 + tz, 0.62F, 0.96F, 1.0F, 0.06F + 0.14F * localGlow,
                    x0 - tx, h, z0 - tz, 0.62F, 0.96F, 1.0F, 0.06F + 0.14F * localGlow);
            }
        }
    }

    /** Subtle luminous halo, pre-lunge focus ring & compact silky comet wake accentuating the miniature 3D Gestalt model. */
    private static void renderMiniGestaltAuraAndTrail(PoseStack pose, MultiBufferSource buf, boolean guard, boolean ally,
                                                      float scale, float age, int windup, int entityId,
                                                      Vec3 dashDir, float[][] localTrail,
                                                      boolean lunging, float appear, float charge) {
        float centerY = 0.22F + (guard ? 0.34F : 0.24F) * scale + Mth.sin(age * 0.34F + entityId) * 0.05F;
        float cr = guard ? 0.34F : (ally ? 0.50F : 0.42F);
        float cg = 0.96F;
        float cb = 1.0F;

        // Soft glowing mist halo right around the miniature 3D model so it stays legible at night & day
        float auraR = (guard ? 1.15F : 0.95F) * scale + 0.16F;
        renderRadialGlowBillboard(pose, buf, 0.0F, centerY, 0.0F, auraR, cr, cg, cb, 0.38F * appear);

        if (!lunging) {
            float ringR = Mth.lerp(charge, auraR * 1.65F, auraR * 0.55F);
            renderRingDisc(pose, buf, ringR, centerY - 0.12F, 0.58F, 0.99F, 1.0F, (0.35F + 0.45F * charge) * appear);
        } else if (age - windup < 4.0F) {
            float burst = 1.0F - (age - windup) / 4.0F;
            renderRadialGlowBillboard(pose, buf, 0.0F, centerY, 0.0F, auraR * (1.4F + (1.0F - burst) * 0.8F),
                0.88F, 1.0F, 1.0F, 0.65F * burst);
        }

        // Sleek compact curving comet ribbon wake behind the miniature 3D Gestalt
        float fx = (float) dashDir.x, fz = (float) dashDir.z;
        float hLen = Mth.sqrt(fx * fx + fz * fz);
        float rx = hLen > 1.0E-4F ? -fz / hLen : 1.0F;
        float rz = hLen > 1.0E-4F ? fx / hLen : 0.0F;

        VertexConsumer whiteVc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = lunging && localTrail.length >= 2 ? localTrail.length - 1 : 0;
        float maxW = (guard ? 0.24F : 0.17F) * (0.65F + scale);
        for (int i = 0; i < segs; i++) {
            float u0 = i / (float) segs;
            float u1 = (i + 1) / (float) segs;
            float x0 = localTrail[i][0], y0 = localTrail[i][1] + centerY, z0 = localTrail[i][2];
            float x1 = localTrail[i + 1][0], y1 = localTrail[i + 1][1] + centerY, z1 = localTrail[i + 1][2];
            float w0 = maxW * (1.0F - u0 * 0.85F);
            float w1 = maxW * (1.0F - u1 * 0.85F);
            float a0 = (1.0F - u0 * 0.85F) * 0.56F * appear;
            float a1 = (1.0F - u1 * 0.94F) * 0.48F * appear;
            quadGradient(whiteVc, m,
                x0 - rx * w0, y0, z0 - rz * w0, cr, cg, cb, a0,
                x0 + rx * w0, y0, z0 + rz * w0, cr, cg, cb, a0,
                x1 + rx * w1, y1, z1 + rz * w1, cr, cg, cb, a1,
                x1 - rx * w1, y1, z1 - rz * w1, cr, cg, cb, a1);
            quadGradient(whiteVc, m,
                x0, y0 - w0 * 0.72F, z0, 0.92F, 1.0F, 1.0F, a0,
                x0, y0 + w0 * 0.72F, z0, 1.0F, 1.0F, 1.0F, a0,
                x1, y1 + w1 * 0.72F, z1, 0.84F, 0.99F, 1.0F, a1,
                x1, y1 - w1 * 0.72F, z1, cr, cg, cb, a1);
        }
    }

    /** Dramatic upward-shooting lunar sky-pillar fired from Phase 3's cloud-flame head before Meteor Traps rain down. */
    private static void renderUpwardBossSkyPillar(PoseStack pose, MultiBufferSource buf, float radius,
                                                  float startY, float age, float totalTicks) {
        float shootU = Mth.clamp(age / 5.5F, 0.0F, 1.0F);
        float shootEase = 1.0F - (1.0F - shootU) * (1.0F - shootU);
        float fadeStart = Math.max(8.0F, totalTicks - 9.0F);
        float fade = age < fadeStart ? 1.0F : 1.0F - Mth.clamp((age - fadeStart) / Math.max(1.0F, totalTicks - fadeStart), 0.0F, 1.0F);
        if (fade <= 0.01F) return;

        float topY = startY + 48.0F * shootEase;
        float pulse = 0.88F + 0.12F * Mth.sin(age * 2.2F);
        float rOuter = radius * (0.95F + 0.22F * pulse) * (0.45F + 0.55F * fade);
        float rCore = radius * 0.44F * (0.45F + 0.55F * fade);

        // Blazing emitter flare right at Phase 3's head
        renderRadialGlowBillboard(pose, buf, 0.0F, startY, 0.0F, radius * 2.15F * fade, 0.58F, 0.98F, 1.0F, 0.88F * fade);
        renderBillboardGlow(pose, buf, 0.0F, startY, 0.0F, radius * 0.95F * fade, 1.0F, 1.0F, 1.0F, 0.96F * fade);

        // Outer electric-cyan column + blazing pure-white inner shaft soaring straight into the sky
        renderVerticalPillarRange(pose, buf, rOuter, startY, topY, 0.34F, 0.93F, 1.0F, 0.68F * fade);
        renderVerticalPillarRange(pose, buf, rCore, startY, topY, 0.96F, 1.0F, 1.0F, 0.94F * fade);

        // 3 surging shock rings rocketing up the beam toward the heavens!
        for (int i = 0; i < 3; i++) {
            float ringP = ((age * 0.11F) + i / 3.0F) % 1.0F;
            float ringY = startY + ringP * (topY - startY);
            float ringR = radius * (1.45F + 0.65F * ringP);
            renderRingDisc(pose, buf, ringR, ringY, 0.72F, 0.99F, 1.0F, (1.0F - ringP) * 0.72F * fade);
        }
    }

    /** Per-trap vertical descending lunar sky-beam telegraph -> comet streak during blazing-fast meteor drop! */
    private static void renderTrapDropSkyBeam(PoseStack pose, MultiBufferSource buf, float age,
                                              int telegraphTicks, int fallTicks, float dropY, float dropH) {
        if (age < telegraphTicks) {
            float p = Mth.clamp(age / Math.max(1.0F, (float) telegraphTicks), 0.0F, 1.0F);
            // Smoothly descends from the sky over the first 3 ticks, then focuses narrower & brighter into drop lock!
            float descendU = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
            float bottomY = Mth.lerp(descendU, 26.0F, 0.05F);
            float topY = 42.0F;
            float focusW = Mth.lerp(p * p, 1.15F, 0.62F);
            float intensity = 0.42F + 0.56F * p;

            renderVerticalPillarRange(pose, buf, focusW, bottomY, topY, 0.34F, 0.95F, 1.0F, 0.54F * intensity);
            renderVerticalPillarRange(pose, buf, focusW * 0.38F, bottomY, topY, 0.96F, 1.0F, 1.0F, 0.86F * intensity);

            // Ground beacon halo + converging lock-on ring on the exact landing spot!
            renderSolidLunarHaloDisc(pose, buf, 2.35F, 0.06F, (0.35F + 0.50F * p) * descendU);
            float lockR = Mth.lerp(p, 2.85F, 0.55F);
            renderRingDisc(pose, buf, lockR, 0.085F, 0.78F, 1.0F, 0.98F, (0.45F + 0.50F * p) * descendU);
            if (descendU > 0.85F) {
                renderRadialGlowBillboard(pose, buf, 0.0F, 0.45F, 0.0F, 1.15F + 0.55F * p, 0.68F, 0.99F, 1.0F, 0.68F * intensity);
            }
        } else {
            // Active meteor plunge: blazing white-cyan comet tail + flashing impact column
            float fallU = Mth.clamp((age - telegraphTicks) / Math.max(1.0F, (float) fallTicks), 0.0F, 1.0F);
            float fade = 1.0F - fallU * 0.45F;
            float tailTop = Math.min(dropH + 10.0F, dropY + 12.0F);
            renderVerticalPillarRange(pose, buf, 0.85F * fade, Math.max(0.05F, dropY), tailTop, 0.46F, 0.96F, 1.0F, 0.68F * fade);
            renderVerticalPillarRange(pose, buf, 0.36F * fade, Math.max(0.05F, dropY), tailTop, 1.0F, 1.0F, 1.0F, 0.95F * fade);
            renderRadialGlowBillboard(pose, buf, 0.0F, dropY + 0.8F, 0.0F, 1.65F, 0.82F, 1.0F, 1.0F, 0.92F);
            renderSolidLunarHaloDisc(pose, buf, 2.55F, 0.06F, 0.82F);
        }
    }

    private static void renderVerticalPillarRange(PoseStack pose, MultiBufferSource buf, float radius,
                                                  float y0, float y1, float r, float g, float b, float a) {
        if (a <= 0.01F || radius <= 0.01F || y1 <= y0) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int sides = 10;
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / sides);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / sides);
            float x0 = Mth.cos(a0) * radius, z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius, z1 = Mth.sin(a1) * radius;
            quad(vc, m, x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0, r, g, b, a);
        }
    }

    private static void renderVerticalPillar(PoseStack pose, MultiBufferSource buf, float radius, float height,
                                             float r, float g, float b, float a) {
        renderVerticalPillarRange(pose, buf, radius, 0.0F, height, r, g, b, a);
    }

    /** Soft radial-gradient billboard glow (bright center fading smoothly to zero alpha at edges). */
    private static void renderRadialGlowBillboard(PoseStack pose, MultiBufferSource buf, float x, float y, float z,
                                                  float radius, float r, float g, float b, float centerAlpha) {
        if (centerAlpha <= 0.01F || radius <= 0.01F) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Quaternionf camRot = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(camRot);
        Matrix4f m = pose.last().pose();
        int segs = 16;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            quadGradient(vc, m,
                0, 0, 0, Math.min(1.0F, r + 0.18F), Math.min(1.0F, g + 0.08F), b, centerAlpha,
                Mth.cos(a0) * radius, Mth.sin(a0) * radius, 0, r, g, b, 0.0F,
                Mth.cos(a1) * radius, Mth.sin(a1) * radius, 0, r, g, b, 0.0F,
                0, 0, 0, Math.min(1.0F, r + 0.18F), Math.min(1.0F, g + 0.08F), b, centerAlpha);
        }
        pose.popPose();
    }

    /**
     * Full solid filled glowing lunar-jade circular floor halo matching DST's Enlightening Meteor Trap (Figure 2):
     * bright milky-mint center -> lush glowing lunar jade full disc -> softly feathered zero-alpha outer glow!
     */
    private static void renderSolidLunarHaloDisc(PoseStack pose, MultiBufferSource buf, float radius, float y, float intensity) {
        if (intensity <= 0.01F || radius <= 0.1F) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = 36;
        float[] radii = { 0.0F, radius * 0.44F, radius * 0.84F, radius * 1.00F, radius * 1.15F };
        float[][] rgba = {
            { 0.86F, 0.99F, 0.94F, 0.72F * intensity }, // milky luminous core right under the crystal
            { 0.64F, 0.97F, 0.89F, 0.56F * intensity }, // rich solid jade-mint inner field
            { 0.52F, 0.94F, 0.86F, 0.42F * intensity }, // full solid disc extending out to exact PULSE_RADIUS
            { 0.48F, 0.94F, 0.90F, 0.24F * intensity }, // soft glowing boundary rim
            { 0.42F, 0.90F, 0.92F, 0.00F }              // smooth outer glow feathering cleanly to transparent
        };
        for (int band = 0; band < radii.length - 1; band++) {
            float r0 = radii[band], r1 = radii[band + 1];
            float[] cIn = rgba[band], cOut = rgba[band + 1];
            for (int i = 0; i < segs; i++) {
                float a0 = (Mth.TWO_PI * i) / segs;
                float a1 = (Mth.TWO_PI * (i + 1)) / segs;
                float ca0 = Mth.cos(a0), sa0 = Mth.sin(a0);
                float ca1 = Mth.cos(a1), sa1 = Mth.sin(a1);
                quadGradient(vc, m,
                    ca0 * r0, y, sa0 * r0, cIn[0], cIn[1], cIn[2], cIn[3],
                    ca0 * r1, y, sa0 * r1, cOut[0], cOut[1], cOut[2], cOut[3],
                    ca1 * r1, y, sa1 * r1, cOut[0], cOut[1], cOut[2], cOut[3],
                    ca1 * r0, y, sa1 * r0, cIn[0], cIn[1], cIn[2], cIn[3]);
            }
        }
    }

    /** Dramatic multi-ring 3D expanding seismic earthquake shockwave for Phase 1 Tantrum & Roll Slam. */
    private static void renderSeismicEarthquakeWave(PoseStack pose, MultiBufferSource buf, float maxRadius, float age, int totalTicks) {
        float p = Mth.clamp(age / Math.max(1.0F, totalTicks), 0.0F, 1.0F);
        float ease = 1.0F - (1.0F - p) * (1.0F - p);
        float r = Mth.lerp(ease, 1.4F, maxRadius);
        float fade = 1.0F - p * p;
        if (fade <= 0.01F) return;

        // 1. Wide luminous leading seismic ground wave ring
        renderRingDisc(pose, buf, r, 0.11F, 0.68F, 0.96F, 1.0F, 0.72F * fade);
        // 2. Trailing inner secondary tremor ring
        if (r > 2.6F) {
            renderRingDisc(pose, buf, r * 0.76F, 0.08F, 0.56F, 0.86F, 0.95F, 0.42F * fade);
        }

        // 3. Raised 3D jagged ground-upheaval shockwave crest wall + 8 radial seismic fracture lines
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = 32;
        float crestH = (0.85F - 0.55F * p) * fade;
        for (int i = 0; i < segs; i++) {
            float a0 = (Mth.TWO_PI * i) / segs;
            float a1 = (Mth.TWO_PI * (i + 1)) / segs;
            float jag0 = 0.75F + 0.35F * Mth.sin(i * 2.3F);
            float jag1 = 0.75F + 0.35F * Mth.sin((i + 1) * 2.3F);
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r;
            float x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            quadGradient(vc, m,
                x0, 0.05F, z0, 0.78F, 0.98F, 1.0F, 0.58F * fade,
                x1, 0.05F, z1, 0.78F, 0.98F, 1.0F, 0.58F * fade,
                x1, 0.05F + crestH * jag1, z1, 0.92F, 0.99F, 1.0F, 0.0F,
                x0, 0.05F + crestH * jag0, z0, 0.92F, 0.99F, 1.0F, 0.0F);
        }
        int cracks = 8;
        for (int c = 0; c < cracks; c++) {
            float ang = (Mth.TWO_PI * c) / cracks + 0.25F;
            renderBeamStrip(pose, buf, r * 0.95F, 0.24F * fade, ang, 0.075F, 0.76F, 0.97F, 1.0F, 0.48F * fade);
        }
    }

    /** Blazing 3D Phase 3 Straight Lunar Laser VFX (shoots from Phase 3's head down the full 22-block path!). */
    private static void renderActiveLaserBeam(PoseStack pose, MultiBufferSource buf, float length, float yawRad,
                                              float headY, int stage, float age, int warnTicks) {
        boolean activeBlast = (stage == 1 || stage == 3);
        float fx = -Mth.sin(yawRad), fz = Mth.cos(yawRad);
        float pulse = 0.82F + 0.18F * Mth.sin(age * 2.6F);

        if (activeBlast) {
            float blastElapsed = stage == 1
                ? Math.max(0.0F, age - warnTicks)
                : Math.max(0.0F, age - (warnTicks + CelestialChampionCombat.P3_SECOND_BLAST_DELAY_TICKS));
            float env = 1.0F - Mth.clamp(blastElapsed / 10.0F, 0.0F, 0.65F);

            // Ground plasma beam (wide outer cyan aura + pure-white hot core)
            renderBeamStrip(pose, buf, length, 2.45F * pulse, yawRad, 0.11F, 0.52F, 0.95F, 1.0F, 0.72F * env);
            renderBeamStrip(pose, buf, length, 0.95F, yawRad, 0.15F, 1.0F, 1.0F, 1.0F, 0.95F * env);
            // Blazing vertical plasma wall along the beam
            renderBeamWall(pose, buf, length, 2.4F * env, yawRad, 0.64F, 0.97F, 1.0F, 0.58F * env);
            renderBeamWall(pose, buf, length, 1.05F * env, yawRad, 1.0F, 1.0F, 1.0F, 0.80F * env);

            // Diagonal 3D sky-to-ground laser firing directly out of Phase 3's cloud-flame head!
            float sweepDist = Mth.clamp(3.0F + blastElapsed * 2.6F, 3.0F, length);
            renderVolumetricRay(pose, buf, 0.0F, headY, 0.0F, fx * sweepDist, 0.35F, fz * sweepDist, 0.62F * env, 0.52F, 0.96F, 1.0F, 0.65F * env);
            renderVolumetricRay(pose, buf, 0.0F, headY, 0.0F, fx * sweepDist, 0.35F, fz * sweepDist, 0.24F * env, 1.0F, 1.0F, 1.0F, 0.96F * env);
            renderRadialGlowBillboard(pose, buf, fx * sweepDist, 0.45F, fz * sweepDist, 1.85F * env, 0.72F, 0.98F, 1.0F, 0.85F * env);
        } else {
            // Stage 2: glowing lunar scorch fissure simmering on the ground before Blast 2 erupts
            float crackle = 0.55F + 0.45F * Mth.sin(age * 1.4F);
            renderBeamStrip(pose, buf, length, 1.05F, yawRad, 0.10F, 0.34F, 0.84F, 0.98F, 0.38F * crackle);
            renderBeamStrip(pose, buf, length, 0.36F, yawRad, 0.13F, 0.85F, 0.99F, 1.0F, 0.52F * crackle);
        }
    }

    /** Blazing 3D Phase 3 Sweeping Laser Arc VFX (sweeping beam from head + curved plasma energy wall!). */
    private static void renderActiveLaserArc(PoseStack pose, MultiBufferSource buf, float radius, float centerYaw,
                                             float headY, int stage, float age, int warnTicks) {
        boolean activeBlast = (stage == 1 || stage == 3);
        float arcRad = (float) CelestialChampionCombat.SWEEP_ARC_RAD;
        float pulse = 0.84F + 0.16F * Mth.sin(age * 2.4F);

        if (activeBlast) {
            float blastElapsed = stage == 1
                ? Math.max(0.0F, age - warnTicks)
                : Math.max(0.0F, age - (warnTicks + CelestialChampionCombat.P3_SECOND_BLAST_DELAY_TICKS));
            float env = 1.0F - Mth.clamp(blastElapsed / 10.0F, 0.0F, 0.62F);

            // Wide glowing curved plasma ribbon + pure-white core filament
            renderArcRibbon(pose, buf, radius, 2.55F * pulse, centerYaw, arcRad, 0.11F, 0.52F, 0.95F, 1.0F, 0.72F * env);
            renderArcRibbon(pose, buf, radius, 0.92F, centerYaw, arcRad, 0.15F, 1.0F, 1.0F, 1.0F, 0.94F * env);
            // Vertical curved plasma curtain rising along the swept arc
            renderArcWall(pose, buf, radius, 2.25F * env, centerYaw, arcRad, 0.64F, 0.97F, 1.0F, 0.54F * env);

            // Live sweeping 3D laser beam tracing from Phase 3's head smoothly across the 75-deg arc!
            float sweepU = Mth.clamp(blastElapsed / 7.5F, 0.0F, 1.0F);
            float curAng = stage == 1
                ? (centerYaw - arcRad * 0.5F + arcRad * sweepU)
                : (centerYaw + arcRad * 0.5F - arcRad * sweepU);
            float tx = -Mth.sin(curAng) * radius;
            float tz = Mth.cos(curAng) * radius;
            renderVolumetricRay(pose, buf, 0.0F, headY, 0.0F, tx, 0.35F, tz, 0.58F * env, 0.54F, 0.96F, 1.0F, 0.65F * env);
            renderVolumetricRay(pose, buf, 0.0F, headY, 0.0F, tx, 0.35F, tz, 0.22F * env, 1.0F, 1.0F, 1.0F, 0.95F * env);
            renderRadialGlowBillboard(pose, buf, tx, 0.45F, tz, 1.75F * env, 0.76F, 0.99F, 1.0F, 0.85F * env);
        } else {
            float crackle = 0.55F + 0.45F * Mth.sin(age * 1.4F);
            renderArcRibbon(pose, buf, radius, 1.10F, centerYaw, arcRad, 0.10F, 0.34F, 0.84F, 0.98F, 0.38F * crackle);
            renderArcRibbon(pose, buf, radius, 0.36F, centerYaw, arcRad, 0.13F, 0.85F, 0.99F, 1.0F, 0.50F * crackle);
        }
    }

    /** Renders a crossed 2-plane volumetric 3D laser ray between two arbitrary entity-local 3D points. */
    private static void renderVolumetricRay(PoseStack pose, MultiBufferSource buf,
                                            float x0, float y0, float z0, float x1, float y1, float z1,
                                            float halfW, float r, float g, float b, float a) {
        Vector3f dir = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
        if (dir.lengthSquared() < 1.0E-4F) return;
        dir.normalize();
        Vector3f upRef = Math.abs(dir.y) > 0.92F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f side1 = new Vector3f(dir).cross(upRef).normalize().mul(halfW);
        Vector3f side2 = new Vector3f(dir).cross(side1).normalize().mul(halfW);
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        quad(vc, m,
            x0 - side1.x, y0 - side1.y, z0 - side1.z,
            x0 + side1.x, y0 + side1.y, z0 + side1.z,
            x1 + side1.x, y1 + side1.y, z1 + side1.z,
            x1 - side1.x, y1 - side1.y, z1 - side1.z,
            r, g, b, a);
        quad(vc, m,
            x0 - side2.x, y0 - side2.y, z0 - side2.z,
            x0 + side2.x, y0 + side2.y, z0 + side2.z,
            x1 + side2.x, y1 + side2.y, z1 + side2.z,
            x1 - side2.x, y1 - side2.y, z1 - side2.z,
            r, g, b, a);
    }

    private static void renderArcWall(PoseStack pose, MultiBufferSource buf, float radius, float height,
                                      float centerYaw, float arcRad, float r, float g, float b, float a) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = pose.last().pose();
        int segs = 18;
        float start = centerYaw - arcRad * 0.5F;
        for (int i = 0; i < segs; i++) {
            float a0 = start + (arcRad * i) / segs;
            float a1 = start + (arcRad * (i + 1)) / segs;
            float x0 = -Mth.sin(a0) * radius, z0 = Mth.cos(a0) * radius;
            float x1 = -Mth.sin(a1) * radius, z1 = Mth.cos(a1) * radius;
            quadGradient(vc, m,
                x0, 0.1F, z0, r, g, b, a,
                x1, 0.1F, z1, r, g, b, a,
                x1, 0.1F + height, z1, 1.0F, 1.0F, 1.0F, 0.0F,
                x0, 0.1F + height, z0, 1.0F, 1.0F, 1.0F, 0.0F);
        }
    }

    private static void quadGradient(VertexConsumer vc, Matrix4f m,
                                     float x0, float y0, float z0, float r0, float g0, float b0, float a0,
                                     float x1, float y1, float z1, float r1, float g1, float b1, float a1,
                                     float x2, float y2, float z2, float r2, float g2, float b2, float a2,
                                     float x3, float y3, float z3, float r3, float g3, float b3, float a3) {
        vc.addVertex(m, x0, y0, z0).setColor(r0, g0, b0, a0).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(m, x1, y1, z1).setColor(r1, g1, b1, a1).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(m, x2, y2, z2).setColor(r2, g2, b2, a2).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(m, x3, y3, z3).setColor(r3, g3, b3, a3).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }
}
