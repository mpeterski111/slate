package com.peter.slate.dungeons.starmob;

import com.peter.slate.dungeons.highlight.HighlightRooms;
import net.minecraft.world.phys.Vec3;

/** Room/range filtering only; walls inside the room never reject a target. */
final class StarMobScope {
    private boolean enteredBoss;

    void reset() { enteredBoss = false; }

    void observe(boolean inDungeon, HighlightRooms.Context room, Vec3 player) {
        if (!inDungeon) return;
        // All dungeon boss arenas are entered outside the clear-room grid.
        // Keep that exclusion if the player later walks into an overlapping grid tile.
        if ((room != null && room.bossBounds() != null)
            || (finite(player) && !HighlightRooms.Cell.at(player.x, player.z).inGrid())) enteredBoss = true;
    }

    boolean allows(boolean bossStarted, HighlightRooms.Context room, Vec3 player) {
        return !enteredBoss && !bossStarted && clearArea(room, player);
    }

    private static boolean clearArea(HighlightRooms.Context room, Vec3 player) {
        return finite(player) && (room == null || room.bossBounds() == null)
            && HighlightRooms.Cell.at(player.x, player.z).inGrid();
    }

    static boolean visible(HighlightRooms.Context room, Vec3 player, Vec3 target, double range) {
        if (!clearArea(room, player) || !finite(target) || !Double.isFinite(range) || range <= 0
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
