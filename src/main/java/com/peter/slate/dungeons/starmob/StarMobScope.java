package com.peter.slate.dungeons.starmob;

import com.peter.slate.dungeons.highlight.HighlightRooms;
import net.minecraft.world.phys.Vec3;

/** Room/range filtering only; walls inside the room never reject a target. */
final class StarMobScope {
    private StarMobScope() { }

    static boolean visible(HighlightRooms.Context room, Vec3 player, Vec3 target, double range) {
        if (!finite(player) || !finite(target) || !Double.isFinite(range) || range <= 0
            || player.distanceToSqr(target) > range * range) return false;
        if (room != null) return room.contains(player.x, player.y, player.z) && room.contains(target.x, target.y, target.z);
        // Unknown rooms stay limited to the current tile instead of leaking into neighboring rooms.
        var cell = HighlightRooms.Cell.at(player.x, player.z);
        return cell.inGrid() && cell.equals(HighlightRooms.Cell.at(target.x, target.z))
            && player.y >= 0 && player.y <= 160 && target.y >= 0 && target.y <= 160;
    }

    private static boolean finite(Vec3 point) {
        return point != null && Double.isFinite(point.x + point.y + point.z);
    }
}
