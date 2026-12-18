package com.peter.slate.slayer.shuriken;

import com.peter.slate.slayer.common.SlayerBossNames;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Locale;

/** Associates the server's boss-name, ownership and status lines without guessing a mob type. */
final class ShurikenTargets {
    record Tag(int id, Vec3 position, Component name) { }
    record Boss(int id, boolean marked) { }
    private ShurikenTargets() { }
    static String plain(Component name) { return SlayerBossNames.plain(name); }
    static boolean bossName(Component name) { return SlayerBossNames.classify(name) != null; }
    static String owner(Component name) { return SlayerBossNames.owner(name); }

    static Boss find(List<Tag> tags, String player) {
        if (player == null || player.isBlank()) return null;
        String me = player.toLowerCase(Locale.ROOT);
        List<Tag> bosses = tags.stream().filter(tag -> bossName(tag.name)).toList();
        Tag owned = null;
        for (Tag candidate : bosses) {
            boolean mine = false, foreign = false;
            for (Tag line : tags) {
                if (!ownershipLine(candidate.position, line.position)) continue;
                String name = owner(line.name);
                if (name == null) continue;
                if (name.equals(me)) mine = true;
                else foreign = true;
            }
            if (!mine || foreign) continue;
            if (owned != null && owned.id != candidate.id) return null;
            owned = candidate;
        }
        if (owned == null) return null;
        boolean marked = ShurikenCues.marker(owned.name);
        if (!marked) for (Tag status : tags) {
            if (!ShurikenCues.marker(status.name)) continue;
            String text = plain(status.name).replace("ᛤ", "");
            if (!me.equals(owner(status.name)) && text.codePoints().anyMatch(Character::isLetterOrDigit)) continue;
            if (nearestBoss(status.position, bosses) == owned.id) { marked = true; break; }
        }
        return new Boss(owned.id, marked);
    }

    private static boolean ownershipLine(Vec3 boss, Vec3 owner) {
        double dx = boss.x - owner.x, dz = boss.z - owner.z, dy = owner.y - boss.y;
        return Double.isFinite(dx + dy + dz) && dx * dx + dz * dz <= 0.75 * 0.75 && dy >= -0.5 && dy <= 2.5;
    }

    private static int nearestBoss(Vec3 status, List<Tag> bosses) {
        double best = Double.POSITIVE_INFINITY, second = Double.POSITIVE_INFINITY;
        int id = -1;
        for (Tag boss : bosses) {
            double dx = status.x - boss.position.x, dz = status.z - boss.position.z, dy = status.y - boss.position.y;
            if (!Double.isFinite(dx + dy + dz) || dx * dx + dz * dz > 1 || Math.abs(dy) > 3) continue;
            double score = dx * dx + dz * dz + dy * dy * 0.01;
            if (score < best) { second = best; best = score; id = boss.id; }
            else if (score < second) second = score;
        }
        return second - best > 0.04 ? id : -1;
    }
}
