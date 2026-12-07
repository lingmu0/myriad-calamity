package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.MyriadCalamity;
import net.xuwu.myriadcalamity.entity.Zomboss;
import net.xuwu.myriadcalamity.entity.ZombossCombat;
import net.xuwu.myriadcalamity.entity.ZombossProjectile;
import net.xuwu.myriadcalamity.entity.ZombossTombstone;
import net.xuwu.myriadcalamity.world.ZombossArena;

/** Renders Dr. Zomboss's Blockbench GeckoLib models (head, legs, RV, tombstones) and voxel elemental spheres. */
public final class ZombossRenderer {
    private static final ResourceLocation PALETTE = MyriadCalamity.id("textures/entity/zomboss_palette.png");
    private static final ResourceLocation HEAD_TEX = MyriadCalamity.id("textures/entity/zomboss_head.png");
    private static final ResourceLocation LEG_TEX = MyriadCalamity.id("textures/entity/zomboss_leg.png");
    private static final ResourceLocation RV_TEX = MyriadCalamity.id("textures/entity/zomboss_rv.png");
    private static final ResourceLocation TOMB_WARDING_TEX = MyriadCalamity.id("textures/entity/zomboss_tombstone_warding.png");
    private static final ResourceLocation TOMB_HEALING_TEX = MyriadCalamity.id("textures/entity/zomboss_tombstone_healing.png");
    private static final ResourceLocation TOMB_FURY_TEX = MyriadCalamity.id("textures/entity/zomboss_tombstone_fury.png");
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

    public static final class PartRenderer extends EntityRenderer<Zomboss.Part> {
        public PartRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override
        public ResourceLocation getTextureLocation(Zomboss.Part part) {
            return part.isHead() ? HEAD_TEX : LEG_TEX;
        }

        @Override
        public void render(Zomboss.Part part, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            Vec3 position = part.getPosition(partial);
            AABB localRoom = ZombossArena.ROOM.move(position.scale(-1));
            PoseStack localSpace = new PoseStack();
            int overlay = OverlayTexture.pack(0, part.hurtTime > 0);

            if (part.isHead()) {
                float headYaw = part.renderHeadYaw(partial);
                float headPitch = part.renderHeadPitch(partial);
                ZombossRoomClip.orientHead(localSpace, headYaw, headPitch);

                double deathAge = part.deathAge(partial);
                double retractAge = part.retractAge(partial);
                float ageTicks = part.tickCount + partial;
                String clip;
                float seconds;
                if (deathAge >= 0) {
                    clip = "death";
                    seconds = (float) (deathAge / 20.0);
                } else if (retractAge >= 0) {
                    clip = "retract";
                    seconds = (float) (retractAge / 20.0);
                } else if (ageTicks < Zomboss.HEAD_ENTER) {
                    clip = "emerge";
                    seconds = ageTicks / 20F;
                } else if (ageTicks < Zomboss.HEAD_ENTER + 24) {
                    clip = "spit";
                    seconds = (ageTicks - Zomboss.HEAD_ENTER) / 20F;
                } else {
                    clip = "idle";
                    seconds = (ageTicks - (Zomboss.HEAD_ENTER + 24)) / 20F;
                }

                float blendTicks = clip.equals("emerge") ? 0.0F : (clip.equals("death") ? 3.5F : 4.5F);
                VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(HEAD_TEX));
                ZombossGeoRenderer.render(part, "head:" + clip, ageTicks, blendTicks,
                    "zomboss_head", "zomboss_head", clip, seconds,
                    pose, localSpace, vertices, localRoom, LightTexture.FULL_BRIGHT, overlay, 0xFFFFFFFF,
                    null, 0.0F, 0.0F);
            } else {
                localSpace.mulPose(Axis.YP.rotationDegrees(180F));
                float clockTicks = part.tickCount + partial;
                double stompAge = part.stompAge(partial);
                double stepAge = part.stepAge(partial);
                String clip;
                float seconds;
                if (stompAge >= 0) {
                    clip = "stomp";
                    seconds = (float) (stompAge / 20.0);
                } else if (stepAge >= 0) {
                    clip = "walk_step";
                    seconds = (float) (stepAge / 20.0);
                } else {
                    clip = "idle";
                    seconds = clockTicks / 20F;
                }

                float blendTicks = clip.equals("idle") ? 5.0F : 3.5F;
                VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(LEG_TEX));
                ZombossGeoRenderer.render(part, "leg:" + clip, clockTicks, blendTicks,
                    "zomboss_leg", "zomboss_leg", clip, seconds,
                    pose, localSpace, vertices, localRoom, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF,
                    null, 0.0F, 0.0F);
            }
            super.render(part, yaw, partial, pose, buffers, light);
        }
    }

    public static final class TombstoneRenderer extends EntityRenderer<ZombossTombstone> {
        public TombstoneRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override
        public ResourceLocation getTextureLocation(ZombossTombstone tombstone) {
            return switch (tombstone.kind()) {
                case WARDING -> TOMB_WARDING_TEX;
                case HEALING -> TOMB_HEALING_TEX;
                case FURY -> TOMB_FURY_TEX;
            };
        }

        @Override
        public void render(ZombossTombstone tombstone, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            String geo = "zomboss_tombstone_" + tombstone.kind().key;
            ResourceLocation tex = getTextureLocation(tombstone);
            PoseStack localSpace = new PoseStack();
            localSpace.mulPose(Axis.YP.rotationDegrees(180F));

            String clip;
            float seconds;
            if (tombstone.tickCount < 15) {
                clip = "emerge";
                seconds = (tombstone.tickCount + partial) / 20F;
            } else if (tombstone.hurtTime > 0) {
                clip = "hurt";
                seconds = Math.max(0, (10 - tombstone.hurtTime + partial) / 20F);
            } else {
                clip = "idle";
                seconds = (tombstone.tickCount + partial) / 20F;
            }

            float clockTicks = tombstone.tickCount + partial;
            float blendTicks = clip.equals("emerge") ? 0.0F : 3.0F;
            int overlay = OverlayTexture.pack(0, tombstone.hurtTime > 0);
            VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
            ZombossGeoRenderer.render(tombstone, "tomb:" + clip, clockTicks, blendTicks,
                geo, "zomboss_tombstone", clip, seconds,
                pose, localSpace, vertices, null, LightTexture.FULL_BRIGHT, overlay, 0xFFFFFFFF,
                null, 0.0F, 0.0F);
            super.render(tombstone, yaw, partial, pose, buffers, light);
        }
    }

    public static final class ProjectileRenderer extends EntityRenderer<ZombossProjectile> {
        public ProjectileRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override
        public ResourceLocation getTextureLocation(ZombossProjectile projectile) {
            return projectile.isRv() ? RV_TEX : PALETTE;
        }

        @Override
        public void render(ZombossProjectile projectile, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            if (projectile.isRv()) {
                AABB localRoom = ZombossArena.ROOM.move(projectile.getPosition(partial).scale(-1));
                PoseStack localSpace = new PoseStack();
                localSpace.mulPose(Axis.YP.rotationDegrees(180F - yaw));
                VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(RV_TEX));
                ZombossGeoRenderer.render("zomboss_rv", "zomboss_rv", "fly", (projectile.tickCount + partial) / 20F,
                    pose, localSpace, vertices, localRoom, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(PALETTE));
                pose.translate(0, projectile.getBbHeight() * .5, 0);
                pose.mulPose(Axis.XP.rotationDegrees(projectile.roll(partial)));
                float cell = projectile.getBbWidth() / 9;
                pose.scale(cell, cell, cell);
                drawBall(pose.last(), vertices, projectile.isFireBall() ? FIRE : ICE);
            }
            pose.popPose();
            super.render(projectile, yaw, partial, pose, buffers, light);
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
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
            .setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
}
