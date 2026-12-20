package com.peter.slate.dungeons.starmob;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Stable one-to-one name-tag matching, using a small spatial index rather than world queries. */
final class StarMobAssociation {
    record Tag(int id, Vec3 position, int expectedBodyId) { }
    record Body(int id, AABB bounds) { }
    private record Cell(int x, int z) {
        static Cell at(double x, double z) { return new Cell((int) Math.floor(x / 2), (int) Math.floor(z / 2)); }
    }
    private record Candidate(int tag, int body, double score) { }

    private StarMobAssociation() { }

    static Map<Integer, Integer> match(List<Tag> tags, List<Body> bodies, Map<Integer, Integer> previous) {
        Map<Cell, List<Body>> grid = new HashMap<>();
        for (var body : bodies) {
            var center = body.bounds().getCenter();
            grid.computeIfAbsent(Cell.at(center.x, center.z), ignored -> new ArrayList<>()).add(body);
        }
        List<Candidate> candidates = new ArrayList<>();
        for (var tag : tags) {
            if (tag.position() == null || !Double.isFinite(tag.position().x + tag.position().y + tag.position().z)) continue;
            Cell cell = Cell.at(tag.position().x, tag.position().z);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var nearby = grid.get(new Cell(cell.x + dx, cell.z + dz));
                if (nearby == null) continue;
                for (var body : nearby) {
                    var box = body.bounds();
                    if (!StarMobLayout.tagFits(tag.position(), box)) continue;
                    var center = box.getCenter();
                    double x = tag.position().x - center.x, z = tag.position().z - center.z;
                    double height = Math.max(0, Math.abs(tag.position().y - box.maxY) - 0.5);
                    double score = x * x + z * z + height * height * 0.04;
                    // IDs and an existing binding break close ties, but cannot beat a much nearer body.
                    if (body.id() == tag.expectedBodyId()) score -= 0.03;
                    if (previous.getOrDefault(tag.id(), Integer.MIN_VALUE) == body.id()) score -= 0.02;
                    candidates.add(new Candidate(tag.id(), body.id(), score));
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score).thenComparingInt(Candidate::tag).thenComparingInt(Candidate::body));
        Map<Integer, Integer> result = new HashMap<>();
        Map<Integer, Integer> owners = new HashMap<>();
        Map<Integer, List<Candidate>> choices = new HashMap<>();
        for (var candidate : candidates) {
            choices.computeIfAbsent(candidate.tag, ignored -> new ArrayList<>()).add(candidate);
            if (result.containsKey(candidate.tag) || owners.containsKey(candidate.body)) continue;
            result.put(candidate.tag, candidate.body);
            owners.put(candidate.body, candidate.tag);
        }
        // Relocate an earlier match when that is the only way to cover another starred mob.
        for (int tag : choices.keySet().stream().sorted().toList())
            if (!result.containsKey(tag)) augment(tag, choices, owners, result, new HashSet<>());
        return result;
    }

    private static boolean augment(int tag, Map<Integer, List<Candidate>> choices, Map<Integer, Integer> owners,
                                   Map<Integer, Integer> result, HashSet<Integer> visited) {
        for (var candidate : choices.getOrDefault(tag, List.of())) {
            if (!visited.add(candidate.body)) continue;
            var owner = owners.get(candidate.body);
            if (owner == null || augment(owner, choices, owners, result, visited)) {
                owners.put(candidate.body, tag);
                result.put(tag, candidate.body);
                return true;
            }
        }
        return false;
    }
}
