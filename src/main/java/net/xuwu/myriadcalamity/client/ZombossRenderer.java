package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.entity.ZombossCombat;
import net.xuwu.myriadcalamity.entity.ZombossProjectile;
import net.xuwu.myriadcalamity.entity.ZombossTombstone;
import net.xuwu.myriadcalamity.entity.ZombossTombstoneRules;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** Renders Dr. Zomboss's Blockbench GeckoLib models (head, legs, RV, tombstones) and voxel elemental spheres. */
public final class ZombossRenderer {
    private static final Identifier PALETTE = MyriadCalamity.id("textures/entity/zomboss_palette.png");
    private static final Identifier HEAD_TEX = MyriadCalamity.id("textures/entity/zomboss_head.png");
    private static final Identifier LEG_TEX = MyriadCalamity.id("textures/entity/zomboss_leg.png");
    private static final Identifier RV_TEX = MyriadCalamity.id("textures/entity/zomboss_rv.png");
    private static final Identifier TOMB_WARDING_TEX = MyriadCalamity.id("textures/entity/zomboss_tombstone_warding.png");
    private static final Identifier TOMB_HEALING_TEX = MyriadCalamity.id("textures/entity/zomboss_tombstone_healing.png");
    private static final Identifier TOMB_FURY_TEX = MyriadCalamity.id("textures/entity/zomboss_tombstone_fury.png");
    private static final Direction[] FACES = Direction.values();
    private static final int[] ICE = {0x2977A2, 0x438FBF, 0x66B1D1, 0x78CBE5, 0x9DDDFA, 0xB9ECFA, 0xD6F7FF, 0xEEFDFE};
    private static final int[] FIRE = {0x3E2025, 0x7E251D, 0xB23722, 0xDE511D, 0xEE7820, 0xFF931E, 0xFFC13C, 0xFFE171};
    private static final List<VoxelFace> BALL_SURFACE = ballSurface();

    private ZombossRenderer() {}

    static void orientHead(PoseStack modelSpace, float yaw, float pitch) {
        modelSpace.translate(0, ZombossCombat.MOUTH_Y, 0);
        modelSpace.mulPose(Axis.YP.rotationDegrees(180F - yaw));
        modelSpace.mulPose(Axis.XP.rotationDegrees(-pitch));
        modelSpace.scale(ZombossCombat.HEAD_SCALE, ZombossCombat.HEAD_SCALE, ZombossCombat.HEAD_SCALE);
        modelSpace.translate(0, -0.8F, 0);
    }

    public static final class PartRenderer extends EntityRenderer<Zomboss.Part, PartRenderer.State> {
        public static final class State extends EntityRenderState {
            UUID ownerKey;
            boolean head;
            AABB localRoom;
            float headYaw;
            float headPitch;
            String clip;
            float seconds;
            float clockTicks;
            float blendTicks;
            int overlay;
        }

        public PartRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override
        public State createRenderState() { return new State(); }

        @Override
        public void extractRenderState(Zomboss.Part part, State state, float partial) {
            super.extractRenderState(part, state, partial);
            Vec3 position = part.getPosition(partial);
            state.ownerKey = part.getUUID();
            state.head = part.isHead();
            state.localRoom = ZombossArena.ROOM.move(position.scale(-1));
            state.overlay = OverlayTexture.pack(0, part.hurtTime > 0);
            float ageTicks = part.tickCount + partial;
            state.clockTicks = ageTicks;

            if (state.head) {
                state.headYaw = part.renderHeadYaw(partial);
                state.headPitch = part.renderHeadPitch(partial);

                double deathAge = part.deathAge(partial);
                double retractAge = part.retractAge(partial);
                if (deathAge >= 0) {
                    state.clip = "death";
                    state.seconds = (float) (deathAge / 20.0);
                } else if (retractAge >= 0) {
                    state.clip = "retract";
                    state.seconds = (float) (retractAge / 20.0);
                } else if (ageTicks < Zomboss.HEAD_ENTER) {
                    state.clip = "emerge";
                    state.seconds = ageTicks / 20F;
                } else if (ageTicks < Zomboss.HEAD_ENTER + 24) {
                    state.clip = "spit";
                    state.seconds = (ageTicks - Zomboss.HEAD_ENTER) / 20F;
                } else {
                    state.clip = "idle";
                    state.seconds = (ageTicks - (Zomboss.HEAD_ENTER + 24)) / 20F;
                }
                state.blendTicks = state.clip.equals("emerge") ? 0.0F : (state.clip.equals("death") ? 3.5F : 4.5F);
            } else {
                double stompAge = part.stompAge(partial);
                double stepAge = part.stepAge(partial);
                if (stompAge >= 0) {
                    state.clip = "stomp";
                    state.seconds = (float) (stompAge / 20.0);
                } else if (stepAge >= 0) {
                    state.clip = "walk_step";
                    state.seconds = (float) (stepAge / 20.0);
                } else {
                    state.clip = "idle";
                    state.seconds = ageTicks / 20F;
                }
                state.blendTicks = state.clip.equals("idle") ? 5.0F : 3.5F;
            }
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            UUID ownerKey = state.ownerKey;
            AABB localRoom = state.localRoom;
            String clip = state.clip;
            float seconds = state.seconds;
            float clockTicks = state.clockTicks;
            float blendTicks = state.blendTicks;
            int overlay = state.overlay;
            if (state.head) {
                float headYaw = state.headYaw;
                float headPitch = state.headPitch;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(HEAD_TEX), (entry, vertices) -> {
                    PoseStack worldPose = new PoseStack();
                    worldPose.last().set(entry);
                    PoseStack localSpace = new PoseStack();
                    ZombossRoomClip.orientHead(localSpace, headYaw, headPitch);
                    ZombossGeoRenderer.render(ownerKey, "head:" + clip, clockTicks, blendTicks,
                        "zomboss_head", "zomboss_head", clip, seconds,
                        worldPose, localSpace, vertices, localRoom, LightCoordsUtil.FULL_BRIGHT, overlay, 0xFFFFFFFF,
                        null, 0.0F, 0.0F);
                });
            } else {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(LEG_TEX), (entry, vertices) -> {
                    PoseStack worldPose = new PoseStack();
                    worldPose.last().set(entry);
                    PoseStack localSpace = new PoseStack();
                    localSpace.mulPose(Axis.YP.rotationDegrees(180F));
                    ZombossGeoRenderer.render(ownerKey, "leg:" + clip, clockTicks, blendTicks,
                        "zomboss_leg", "zomboss_leg", clip, seconds,
                        worldPose, localSpace, vertices, localRoom, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                        null, 0.0F, 0.0F);
                });
            }
            super.submit(state, pose, collector, camera);
        }
    }

    public static final class TombstoneRenderer extends EntityRenderer<ZombossTombstone, TombstoneRenderer.State> {
        public static final class State extends EntityRenderState {
            UUID ownerKey;
            String geo;
            Identifier texture;
            String clip;
            float seconds;
            float clockTicks;
            float blendTicks;
            int overlay;
        }

        public TombstoneRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override
        public State createRenderState() { return new State(); }

        private static Identifier textureFor(ZombossTombstoneRules.Kind kind) {
            return switch (kind) {
                case WARDING -> TOMB_WARDING_TEX;
                case HEALING -> TOMB_HEALING_TEX;
                case FURY -> TOMB_FURY_TEX;
            };
        }

        @Override
        public void extractRenderState(ZombossTombstone tombstone, State state, float partial) {
            super.extractRenderState(tombstone, state, partial);
            ZombossTombstoneRules.Kind kind = tombstone.kind();
            state.ownerKey = tombstone.getUUID();
            state.geo = "zomboss_tombstone_" + kind.key;
            state.texture = textureFor(kind);
            float clockTicks = tombstone.tickCount + partial;
            if (tombstone.tickCount < 15) {
                state.clip = "emerge";
                state.seconds = clockTicks / 20F;
            } else if (tombstone.hurtTime > 0) {
                state.clip = "hurt";
                state.seconds = Math.max(0, (10 - tombstone.hurtTime + partial) / 20F);
            } else {
                state.clip = "idle";
                state.seconds = clockTicks / 20F;
            }
            state.clockTicks = clockTicks;
            state.blendTicks = state.clip.equals("emerge") ? 0.0F : 3.0F;
            state.overlay = OverlayTexture.pack(0, tombstone.hurtTime > 0);
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            UUID ownerKey = state.ownerKey;
            String geo = state.geo;
            String clip = state.clip;
            float seconds = state.seconds;
            float clockTicks = state.clockTicks;
            float blendTicks = state.blendTicks;
            int overlay = state.overlay;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.texture), (entry, vertices) -> {
                PoseStack worldPose = new PoseStack();
                worldPose.last().set(entry);
                PoseStack localSpace = new PoseStack();
                localSpace.mulPose(Axis.YP.rotationDegrees(180F));
                ZombossGeoRenderer.render(ownerKey, "tomb:" + clip, clockTicks, blendTicks,
                    geo, "zomboss_tombstone", clip, seconds,
                    worldPose, localSpace, vertices, null, LightCoordsUtil.FULL_BRIGHT, overlay, 0xFFFFFFFF,
                    null, 0.0F, 0.0F);
            });
            super.submit(state, pose, collector, camera);
        }
    }

    public static final class ProjectileRenderer extends EntityRenderer<ZombossProjectile, ProjectileRenderer.State> {
        public static final class State extends EntityRenderState {
            boolean rv;
            boolean fireBall;
            float yaw;
            float seconds;
            float roll;
            float bbWidth;
            float bbHeight;
            AABB localRoom;
        }

        public ProjectileRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override
        public State createRenderState() { return new State(); }

        @Override
        public void extractRenderState(ZombossProjectile projectile, State state, float partial) {
            super.extractRenderState(projectile, state, partial);
            state.rv = projectile.isRv();
            state.fireBall = projectile.isFireBall();
            state.yaw = Mth.rotLerp(partial, projectile.yRotO, projectile.getYRot());
            state.seconds = (projectile.tickCount + partial) / 20F;
            state.roll = projectile.roll(partial);
            state.bbWidth = projectile.getBbWidth();
            state.bbHeight = projectile.getBbHeight();
            state.localRoom = state.rv ? ZombossArena.ROOM.move(projectile.getPosition(partial).scale(-1)) : null;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (state.rv) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(RV_TEX), (entry, vertices) -> {
                    PoseStack worldPose = new PoseStack();
                    worldPose.last().set(entry);
                    PoseStack localSpace = new PoseStack();
                    localSpace.mulPose(Axis.YP.rotationDegrees(180F - state.yaw));
                    ZombossGeoRenderer.render("zomboss_rv", "zomboss_rv", "fly", state.seconds,
                        worldPose, localSpace, vertices, state.localRoom, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                });
            } else {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
                pose.translate(0, state.bbHeight * .5, 0);
                pose.mulPose(Axis.XP.rotationDegrees(state.roll));
                float cell = state.bbWidth / 9;
                pose.scale(cell, cell, cell);
                int[] palette = state.fireBall ? FIRE : ICE;
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(PALETTE),
                    (entry, vertices) -> drawBall(entry, vertices, palette));
                pose.popPose();
            }
            super.submit(state, pose, collector, camera);
        }
    }

    private record VoxelFace(Direction side, int x, int y, int z, int tint) {}

    private static List<VoxelFace> ballSurface() {
        var surface = new ArrayList<VoxelFace>();
        for (int x = -4; x <= 4; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -4; z <= 4; z++) {
                    if (!insideBall(x, y, z)) continue;
                    int tint = Math.floorMod(x * 17 + z * 31 + y * 13 + (x - y) * (y - z), ICE.length);
                    for (Direction side : FACES) {
                        if (!insideBall(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ())) {
                            surface.add(new VoxelFace(side, x, y, z, tint));
                        }
                    }
                }
            }
        }
        return List.copyOf(surface);
    }

    private static boolean insideBall(int x, int y, int z) { return x * x + y * y + z * z <= 18; }

    private static void drawBall(PoseStack.Pose pose, VertexConsumer vertices, int[] palette) {
        for (VoxelFace cell : BALL_SURFACE) {
            face(pose, vertices, cell.side, palette[cell.tint], cell.x - .5F, cell.y - .5F, cell.z - .5F,
                cell.x + .5F, cell.y + .5F, cell.z + .5F);
        }
    }

    private static void face(PoseStack.Pose pose, VertexConsumer vertices, Direction side, int color,
                             float x0, float y0, float z0, float x1, float y1, float z1) {
        switch (side) {
            case DOWN -> quad(pose, vertices, side, color, x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z1);
            case UP -> quad(pose, vertices, side, color, x0,y1,z1, x1,y1,z1, x1,y1,z0, x0,y1,z0);
            case NORTH -> quad(pose, vertices, side, color, x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0);
            case SOUTH -> quad(pose, vertices, side, color, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1);
            case WEST -> quad(pose, vertices, side, color, x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0);
            case EAST -> quad(pose, vertices, side, color, x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1);
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vertices, Direction side, int color,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(pose, vertices, side, color, ax, ay, az);
        vertex(pose, vertices, side, color, bx, by, bz);
        vertex(pose, vertices, side, color, cx, cy, cz);
        vertex(pose, vertices, side, color, dx, dy, dz);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vertices, Direction side, int color, float x, float y, float z) {
        vertices.addVertex(pose, x, y, z).setColor(0xFF000000 | color).setUv(.5F, .5F)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
            .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
}
