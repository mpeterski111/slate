package com.peter.slate.slayer.bossesp;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

final class BossAssociation {
    record Body(int id, AABB bounds) { }
    record Owner(Vec3 position, String name) { }
    private BossAssociation() { }

    static int body(Vec3 tag, List<Body> candidates) {
        if (tag == null || !Double.isFinite(tag.x + tag.y + tag.z)) return -1;
        int selected = -1;
        double best = Double.POSITIVE_INFINITY, second = Double.POSITIVE_INFINITY;
        for (Body body : candidates) {
            AABB box = body.bounds;
            if (!Double.isFinite(box.minX + box.minY + box.minZ + box.maxX + box.maxY + box.maxZ)
                || box.getXsize() <= 0 || box.getYsize() <= 0 || box.getZsize() <= 0) continue;
            Vec3 center = box.getCenter();
            double dx = tag.x - center.x, dz = tag.z - center.z, dy = tag.y - box.maxY;
            if (Math.abs(dx) > Math.max(0.85, box.getXsize() / 2 + 0.35)
                || Math.abs(dz) > Math.max(0.85, box.getZsize() / 2 + 0.35)
                || tag.y < box.minY - 0.25 || tag.y > box.maxY + 3) continue;
            double score = dx * dx + dz * dz + dy * dy * 0.02;
            if (score < best) { second = best; best = score; selected = body.id; }
            else if (score < second) second = score;
        }
        return second - best > 0.04 ? selected : -1;
    }

    static boolean owned(Vec3 tag, List<Owner> owners, String player) {
        if (player == null || player.isBlank()) return false;
        boolean mine = false;
        for (Owner owner : owners) {
            if (owner.name == null) continue;
            double dx = tag.x - owner.position.x, dz = tag.z - owner.position.z, dy = owner.position.y - tag.y;
            if (!Double.isFinite(dx + dy + dz) || dx * dx + dz * dz > 0.75 * 0.75 || dy < -0.5 || dy > 2.5) continue;
            if (!owner.name.equalsIgnoreCase(player)) return false;
            mine = true;
        }
        return mine;
    }
}
