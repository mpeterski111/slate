package com.peter.slate.dungeons.starmob;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class StarMobLayout {
    private static final double PADDING = 0.02;

    private StarMobLayout() { }

    /** Preserve scaled hitboxes and custom offsets while following interpolated movement. */
    static AABB box(AABB bounds, Vec3 current, Vec3 interpolated, Vec3 camera) {
        if (!valid(bounds) || !finite(current) || !finite(interpolated) || !finite(camera)) return null;
        AABB result = bounds.move(interpolated.x - current.x - camera.x,
            interpolated.y - current.y - camera.y, interpolated.z - current.z - camera.z).inflate(PADDING);
        return valid(result) ? result : null;
    }

    static boolean tagFits(Vec3 tag, AABB bounds) {
        if (!finite(tag) || !valid(bounds)) return false;
        var center = bounds.getCenter();
        return Math.abs(tag.x - center.x) <= Math.max(0.65, bounds.getXsize() / 2 + 0.25)
            && Math.abs(tag.z - center.z) <= Math.max(0.65, bounds.getZsize() / 2 + 0.25)
            && tag.y >= bounds.maxY - 0.6 && tag.y <= bounds.maxY + 3;
    }

    private static boolean finite(Vec3 point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }

    private static boolean valid(AABB box) {
        return box != null && Double.isFinite(box.minX) && Double.isFinite(box.minY) && Double.isFinite(box.minZ)
            && Double.isFinite(box.maxX) && Double.isFinite(box.maxY) && Double.isFinite(box.maxZ)
            && box.getXsize() > 0 && box.getYsize() > 0 && box.getZsize() > 0;
    }
}
