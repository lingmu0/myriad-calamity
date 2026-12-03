package net.xuwu.myriadcalamity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.xuwu.myriadcalamity.entity.ZombossCombat;

final class ZombossRoomClip {
    record Vertex(Vec3 pos, float u, float v) {}

    private ZombossRoomClip() {}

    static void orientHead(PoseStack modelSpace, float yaw, float pitch) {
        modelSpace.translate(0, ZombossCombat.MOUTH_Y, 0);
        modelSpace.mulPose(Axis.YP.rotationDegrees(180F - yaw));
        modelSpace.mulPose(Axis.XP.rotationDegrees(-pitch));
        modelSpace.scale(ZombossCombat.HEAD_SCALE, ZombossCombat.HEAD_SCALE, ZombossCombat.HEAD_SCALE);
        modelSpace.translate(0, -0.8F, 0);
    }

    static List<Vec3> polygon(List<Vec3> vertices, AABB room) {
        List<Vec3> clipped = plane(vertices, 0, room.minX, true);
        clipped = plane(clipped, 0, room.maxX, false);
        clipped = plane(clipped, 1, room.minY, true);
        clipped = plane(clipped, 1, room.maxY, false);
        clipped = plane(clipped, 2, room.minZ, true);
        return plane(clipped, 2, room.maxZ, false);
    }

    static List<Vertex> texturedPolygon(List<Vertex> vertices, AABB room) {
        List<Vertex> clipped = texturedPlane(vertices, 0, room.minX, true);
        clipped = texturedPlane(clipped, 0, room.maxX, false);
        clipped = texturedPlane(clipped, 1, room.minY, true);
        clipped = texturedPlane(clipped, 1, room.maxY, false);
        clipped = texturedPlane(clipped, 2, room.minZ, true);
        return texturedPlane(clipped, 2, room.maxZ, false);
    }

    private static List<Vec3> plane(List<Vec3> input, int axis, double edge, boolean minimum) {
        if (input.isEmpty()) return input;
        var result = new ArrayList<Vec3>(input.size() + 1);
        Vec3 last = input.get(input.size() - 1);
        double previousDistance = distance(last, axis, edge, minimum);
        for (Vec3 current : input) {
            double distance = distance(current, axis, edge, minimum);
            if ((distance >= 0) != (previousDistance >= 0)) {
                Vec3 crossing = last.lerp(current, previousDistance / (previousDistance - distance));
                result.add(snap(crossing, axis, edge));
            }
            if (distance >= 0) result.add(current);
            last = current;
            previousDistance = distance;
        }
        return result;
    }

    private static List<Vertex> texturedPlane(List<Vertex> input, int axis, double edge, boolean minimum) {
        if (input.isEmpty()) return input;
        var result = new ArrayList<Vertex>(input.size() + 1);
        Vertex last = input.get(input.size() - 1);
        double previousDistance = distance(last.pos, axis, edge, minimum);
        for (Vertex current : input) {
            double distance = distance(current.pos, axis, edge, minimum);
            if ((distance >= 0) != (previousDistance >= 0)) {
                double t = previousDistance / (previousDistance - distance);
                Vec3 crossing = snap(last.pos.lerp(current.pos, t), axis, edge);
                result.add(new Vertex(crossing, Mth.lerp((float) t, last.u, current.u), Mth.lerp((float) t, last.v, current.v)));
            }
            if (distance >= 0) result.add(current);
            last = current;
            previousDistance = distance;
        }
        return result;
    }

    private static Vec3 snap(Vec3 crossing, int axis, double edge) {
        return switch (axis) {
            case 0 -> new Vec3(edge, crossing.y, crossing.z);
            case 1 -> new Vec3(crossing.x, edge, crossing.z);
            default -> new Vec3(crossing.x, crossing.y, edge);
        };
    }

    private static double distance(Vec3 point, int axis, double edge, boolean minimum) {
        double coordinate = switch (axis) {
            case 0 -> point.x;
            case 1 -> point.y;
            default -> point.z;
        };
        return minimum ? coordinate - edge : edge - coordinate;
    }
}
