package com.peter.slate.dungeons.starmob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.google.gson.Gson;
import com.peter.slate.dungeons.highlight.HighlightGeometry;
import com.peter.slate.dungeons.highlight.HighlightRooms;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Map;

public final class StarMobChecks {
    public static void main(String[] args) {
        layout();
        scope();
        configuration();
        association();
        fillVisibility();
        check(StarMobNames.classify(null) == null, "ignore unnamed entities");
        check(StarMobNames.classify(Component.literal("Zombie")) == null, "ignore unstarred names");
        check(StarMobNames.classify(Component.literal("✯ Zombie")) == StarMobNames.Kind.STAR, "recolored dungeon stars still identify mobs");
        check(StarMobNames.classify(Component.literal("★ Zombie")) == null, "other decorative star symbols are ignored");
        check(StarMobNames.classify(Component.literal("§6✯ §cWithermancer")) == StarMobNames.Kind.TANK, "legacy formatted markers do not need component colors");
        check(StarMobNames.classify(star("Zombie")) == StarMobNames.Kind.STAR, "ordinary starred mob");
        check(StarMobNames.classify(star("Withermancer")) == StarMobNames.Kind.TANK, "tank category");
        check(StarMobNames.classify(star("Lost Adventurer")) == StarMobNames.Kind.MINI, "miniboss category");
        check(StarMobNames.classify(star("Shadow Assassin")) == StarMobNames.Kind.MINI, "starred Shadow Assassin");
        check(StarMobNames.classify(Component.literal("Shadow Assassin")) == StarMobNames.Kind.MINI, "unstarred Shadow Assassin NPC name");
        check(StarMobNames.classify(Component.literal("[Lv200] Shadow Assassin 20M/20M❤").withStyle(ChatFormatting.RED))
            == StarMobNames.Kind.MINI, "unstarred Shadow Assassin tag with level and health");
        check(StarMobNames.isShadowAssassin("§cShadow Assassin §a1,234.5k❤"), "legacy formatted Shadow Assassin name");
        check(!StarMobNames.isShadowAssassin(null) && !StarMobNames.isShadowAssassin("ShadowAssassin")
            && !StarMobNames.isShadowAssassin("Shadow Assassin's Chestplate")
            && !StarMobNames.isShadowAssassin("Player hit Shadow Assassin"), "player names, item names and unrelated text do not match");
        check(StarMobNames.classify(Component.literal("Lost Adventurer")) == null, "ordinary unstarred mobs keep existing filtering");
        check(StarMobNames.classify(star("Fel")) == StarMobNames.Kind.FEL, "fel category");
        check(StarMobNames.classify(Component.literal("✯ Zombie").withStyle(ChatFormatting.GOLD))
            == StarMobNames.Kind.STAR, "root-level star styles");
        check(StarMobNames.classify(Component.empty().append(Component.empty().append(star("Zombie"))))
            == StarMobNames.Kind.STAR, "nested star styles");
        check(StarMobNames.bodyId(100, "✯ Zombie") == 99, "normal name-tag offset");
        check(StarMobNames.bodyId(100, "✯ Withermancer") == 97, "Withermancer name-tag offset");

        List<float[]> points = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int[] widths = {0};
        VertexConsumer recorder = (VertexConsumer) Proxy.newProxyInstance(
            VertexConsumer.class.getClassLoader(), new Class<?>[]{VertexConsumer.class}, (proxy, method, values) -> {
                if (method.getName().equals("addVertex") && values.length == 4) {
                    points.add(new float[]{(float) values[1], (float) values[2], (float) values[3]});
                }
                if (method.getName().equals("setColor") && values.length == 1) colors.add((int) values[0]);
                if (method.getName().equals("setLineWidth")) {
                    check((float) values[0] == 3f, "configured outline width");
                    widths[0]++;
                }
                return method.getReturnType() == VertexConsumer.class ? proxy : null;
            });
        AABB box = new AABB(-1, -2, -3, 1, 2, 3);
        StarMobBoxes.outline(new PoseStack().last(), recorder, box, 0xFF00FF00, 3);
        check(points.size() == 24 && widths[0] == 24, "twelve box edges, without entity glow");
        for (int i = 0; i < points.size(); i += 2) {
            int differences = 0;
            for (int axis = 0; axis < 3; axis++) if (points.get(i)[axis] != points.get(i + 1)[axis]) differences++;
            check(differences == 1, "outline has edges rather than diagonals");
        }
        points.clear();
        colors.clear();
        StarMobBoxes.fill(new PoseStack().last(), recorder, box, 0x4000FF00);
        check(points.size() == 24, "six filled faces");
        check(colors.stream().allMatch(color -> color == 0x4000FF00), "fill preserves configured transparency");
        points.clear();
        colors.clear();
        AABB facing = new AABB(2, 3, 4, 3, 5, 6);
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, facing, 0x4000FF00);
        check(points.size() == 12, "only three camera-facing surfaces, without back-face alpha buildup");
        for (int i = 0; i < 4; i++) check(points.get(i)[2] == 4, "near Z surface");
        for (int i = 4; i < 8; i++) check(points.get(i)[1] == 3, "near Y surface");
        for (int i = 8; i < 12; i++) check(points.get(i)[0] == 2, "near X surface");
        check(colors.stream().allMatch(color -> color == 0x4000FF00), "single-surface opacity remains exact");
        points.clear();
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, new AABB(-3, -5, -6, -2, -3, -4), 0x4000FF00);
        check(points.size() == 12, "opposite viewing direction also has three near surfaces");
        for (int i = 0; i < 4; i++) check(points.get(i)[2] == -4, "opposite near Z surface");
        for (int i = 4; i < 8; i++) check(points.get(i)[1] == -3, "opposite near Y surface");
        for (int i = 8; i < 12; i++) check(points.get(i)[0] == -2, "opposite near X surface");
        points.clear();
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, new AABB(-1, -1, 4, 1, 1, 6), 0x4000FF00);
        check(points.size() == 4, "straight-on view draws one surface");
        points.clear();
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, box, 0x4000FF00);
        check(points.isEmpty(), "inside a box cannot fill the entire camera");
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, facing, 0x0000FF00);
        check(points.isEmpty(), "zero-opacity fill emits no geometry");
        StarMobBoxes.line(new PoseStack().last(), recorder, new Vec3(0, 0, -0.2), new Vec3(3, 4, 5), 0xFF55FFFF, 3);
        check(points.size() == 2, "tracer is one line with two endpoints");
        check(Math.abs(points.get(0)[2] + 0.2f) < 0.00001 && points.get(1)[0] == 3
            && points.get(1)[1] == 4 && points.get(1)[2] == 5, "tracer preserves camera-relative endpoints");
        points.clear();
        StarMobBoxes.line(new PoseStack().last(), recorder, Vec3.ZERO, Vec3.ZERO, 0xFFFFFFFF, 3);
        StarMobBoxes.line(new PoseStack().last(), recorder, new Vec3(Double.NaN, 0, 0), Vec3.ZERO, 0xFFFFFFFF, 3);
        StarMobBoxes.line(new PoseStack().last(), recorder, Vec3.ZERO, new Vec3(0, 0, 1), 0x00FFFFFF, 3);
        check(points.isEmpty(), "invalid, degenerate and invisible tracers emit no vertices");
        System.out.println("Star Mob ESP detection and geometry checks passed.");
    }

    private static void configuration() {
        var config = new Gson().fromJson("{\"style\":\"Filled\",\"fillOpacity\":100,\"starRgb\":16777215}", StarMobConfig.class);
        config.normalize();
        check(config.style.equals("Outline") && config.fillOpacity == 15 && !config.hideInvisible,
            "opaque legacy fill migrates to clear outlines with invisible mobs included");
        check(config.starRgb == 0xFFFFFF && config.range == 160, "migration preserves colors and adds longer default range");
        config.style = "Filled";
        config.fillOpacity = 40;
        config.hideInvisible = true;
        config.normalize();
        check(config.style.equals("Filled") && config.fillOpacity == 40 && config.hideInvisible, "migration runs once and preserves subsequent style and visibility choices");
        config.range = Integer.MAX_VALUE;
        config.lineWidth = 99;
        config.fillOpacity = 100;
        config.normalize();
        check(config.range == 256 && config.lineWidth == 6 && config.fillOpacity == 40, "settings cap range, line width and opaque fills");
        config.range = -1;
        config.fillOpacity = -1;
        config.normalize();
        check(config.range == 16 && config.fillOpacity == 0, "range minimum and transparent fill");
        var previousRelease = new Gson().fromJson("{\"renderRevision\":1,\"style\":\"Both\",\"fillOpacity\":25,\"hideInvisible\":true}", StarMobConfig.class);
        previousRelease.normalize();
        check(!previousRelease.hideInvisible && previousRelease.style.equals("Both") && previousRelease.fillOpacity == 25,
            "existing transparent custom style stays while hidden mobs are restored once");
    }

    private static void fillVisibility() {
        int near = StarMobVisuals.fillColor(0xFFFFFF, 40, 1);
        int far = StarMobVisuals.fillColor(0xFFFFFF, 40, 144);
        check((near >>> 24) <= 16 && (far >>> 24) == 102 && (near & 0xFFFFFF) == 0xFFFFFF,
            "close white boxes are at most six percent opacity; distant fills retain the setting");
        check(StarMobVisuals.fillColor(0x00FFFF, 0, 10) == 0, "disabled fill emits no color");
        check(StarMobVisuals.fillColor(0x00FFFF, 100, 144) >>> 24 == 102, "bad opacity cannot make opaque boxes");
        check(StarMobVisuals.fillColor(0xFFFFFF, 40, Double.NaN) == 0, "invalid distance does not draw");
        int last = 0;
        for (int distance = 0; distance <= 30; distance++) {
            int alpha = StarMobVisuals.fillColor(0x55FFFF, 25, distance * distance) >>> 24;
            check(alpha >= last && alpha <= 64, "fill smoothly fades near camera without overshooting its setting");
            last = alpha;
        }
    }

    private static void association() {
        var box = new AABB(-0.3, 0, -0.3, 0.3, 2, 0.3);
        var first = new StarMobAssociation.Body(9, box);
        var second = new StarMobAssociation.Body(10, box.move(0.02, 0, 0));
        var a = new StarMobAssociation.Tag(100, new Vec3(0, 3, 0), 9);
        var b = new StarMobAssociation.Tag(101, new Vec3(0.02, 3, 0), 10);
        for (float height : new float[]{0, 1, 1.975f}) {
            var attachment = net.minecraft.world.entity.EntityDimensions.fixed(0.5f, height).attachments()
                .getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, 0);
            check(attachment != null, "Minecraft provides the armor stand name-tag anchor");
            var anchor = new Vec3(0, 2 - height, 0).add(attachment);
            var label = new StarMobAssociation.Tag(100, anchor, 9);
            check(StarMobAssociation.match(List.of(label), List.of(first), Map.of()).equals(Map.of(100, 9)),
                "marker, small and normal stands match by their visible label height");
        }
        var both = StarMobAssociation.match(List.of(a, b), List.of(first, second), Map.of());
        check(both.equals(Map.of(100, 9, 101, 10)), "overlapping starred mobs each get their own body rather than disappearing");
        check(StarMobAssociation.match(List.of(b, a), List.of(second, first), both).equals(both), "input order does not flicker crowded bindings");
        check(StarMobAssociation.match(List.of(a), List.of(), Map.of()).isEmpty(), "unloaded body is not fabricated");
        check(StarMobAssociation.match(List.of(a), List.of(first), Map.of()).equals(Map.of(100, 9)), "late-spawning last mob is matched on the next update");
        check(StarMobAssociation.match(List.of(), List.of(first), both).isEmpty(), "removed marker clears old binding");
        check(StarMobAssociation.match(List.of(a), List.of(), both).isEmpty(), "removed body clears old binding");
        var misleadingId = new StarMobAssociation.Tag(100, new Vec3(0, 3, 0), 10);
        check(StarMobAssociation.match(List.of(misleadingId), List.of(first,
            new StarMobAssociation.Body(10, box.move(0.55, 0, 0))), Map.of()).get(100) == 9,
            "a wrong entity ID cannot override a clearly closer mob");
        var unknownId = new StarMobAssociation.Tag(100, new Vec3(0, 3, 0), 999);
        check(StarMobAssociation.match(List.of(unknownId), List.of(first,
            new StarMobAssociation.Body(10, box)), Map.of(100, 10)).get(100) == 10,
            "previous binding resolves overlapping bodies without hopping");
        var constrained = new StarMobAssociation.Tag(101, new Vec3(-0.6, 3, 0), 999);
        var reassigned = StarMobAssociation.match(List.of(a, constrained), List.of(first,
            new StarMobAssociation.Body(10, box.move(0.6, 0, 0))), Map.of());
        check(reassigned.equals(Map.of(100, 10, 101, 9)), "matching relocates a flexible tag instead of dropping the only candidate for another mob");
        var floorTag = new StarMobAssociation.Tag(102, new Vec3(0, 0, 0), 9);
        var invalidTag = new StarMobAssociation.Tag(103, new Vec3(Double.NaN, 3, 0), 9);
        check(StarMobAssociation.match(List.of(floorTag, invalidTag), List.of(first), Map.of()).isEmpty(),
            "wrong elevation and invalid positions cannot select a nearby mob");
        for (int step = 0; step < 40; step++) {
            double x = -5 + step * 0.25;
            var moving = new StarMobAssociation.Tag(100, new Vec3(x, 3, -4), 9);
            var body = new StarMobAssociation.Body(9, box.move(x, 0, -4));
            both = StarMobAssociation.match(List.of(moving), List.of(body), both);
            check(both.equals(Map.of(100, 9)), "moving target is refreshed on every tick across spatial cells");
        }
    }

    private static void scope() {
        var first = new HighlightRooms.Cell(0, 0);
        var second = new HighlightRooms.Cell(1, 0);
        var room = new HighlightRooms.Context("room:test", "Test", null, Set.of(first, second), null);
        var player = new Vec3(-185, 70, -185);
        var otherTile = new Vec3(-153, 70, -185);
        check(StarMobScope.visible(room, player, otherTile, 160), "whole multi-tile room stays visible through walls");
        check(!StarMobScope.visible(room, player, new Vec3(-121, 70, -185), 160), "adjacent room is hidden even within range");
        check(!StarMobScope.visible(room, new Vec3(-121, 70, -185), player, 160), "leaving cached room immediately hides old targets");
        check(StarMobScope.visible(null, player, player.add(10, 0, 0), 160), "unknown room safely keeps current tile");
        check(!StarMobScope.visible(null, player, otherTile, 160), "unknown room does not leak across room boundaries");
        check(!StarMobScope.visible(null, new Vec3(1000, 70, 1000), new Vec3(1001, 70, 1000), 160), "outside dungeon grid has no fallback highlights");
        check(StarMobScope.visible(room, player, otherTile, 32), "inclusive range boundary");
        check(!StarMobScope.visible(room, player, otherTile, 31.9), "range limit enforced");
        check(!StarMobScope.visible(room, player, otherTile, Double.NaN), "invalid range rejected");
        check(!StarMobScope.visible(room, player, new Vec3(Double.NaN, 0, 0), 160), "invalid target rejected");
        var boss = new HighlightRooms.Context("boss:F7", "F7 Boss", null, Set.of(),
            new HighlightGeometry.Bounds(-8, 0, -8, 134, 256, 147));
        check(!StarMobScope.visible(boss, new Vec3(0, 180, 0), new Vec3(100, 180, 0), 160), "boss mobs never receive Star Mob ESP");
        check(!StarMobScope.visible(boss, new Vec3(0, 180, 0), new Vec3(135, 180, 0), 160), "boss room bounds enforced");
        for (String mode : List.of("F", "M")) for (int floor = 1; floor <= 7; floor++) {
            String name = mode + floor;
            // Even an arena overlapping a normal map tile must be rejected by its boss context.
            var arena = new HighlightRooms.Context("boss:" + name, name + " Boss", null, Set.of(),
                new HighlightGeometry.Bounds(-200, 0, -200, 0, 256, 0));
            check(!StarMobScope.visible(arena, player, player.add(1, 0, 0), 160), "all boss floors are excluded: " + name);
        }
        var gate = new StarMobScope();
        check(gate.allows(false, room, player), "new dungeon clear allows ESP");
        check(!gate.allows(true, room, player), "boss-start cue hides cached clear targets immediately");
        check(!gate.allows(false, room, new Vec3(20, 70, 20)), "arena entry is blocked before room detection or dialogue catches up");
        gate.observe(true, null, new Vec3(20, 70, 20));
        check(!gate.allows(false, room, player), "boss entry stays blocked if coordinates later overlap clear tiles or module is toggled");
        gate.reset();
        check(gate.allows(false, room, player), "new world or disconnect restores clear-room behavior");
        gate.observe(false, null, new Vec3(20, 70, 20));
        check(gate.allows(false, room, player), "lobby coordinates cannot poison the next dungeon");
        gate.observe(true, boss, player);
        check(!gate.allows(false, room, player), "recognized boss context latches the exclusion");
    }

    private static void layout() {
        AABB scaled = new AABB(9, 20.2, 29, 11, 24.2, 31);
        Vec3 current = new Vec3(10, 20, 30);
        Vec3 interpolated = new Vec3(9.5, 19, 28);
        Vec3 camera = new Vec3(8, 18, 25);
        AABB box = StarMobLayout.box(scaled, current, interpolated, camera);
        close(box.getXsize(), 2.04, "runtime scaled width is retained");
        close(box.getYsize(), 4.04, "runtime scaled height is retained");
        close(box.minY, 1.18, "custom vertical offset survives interpolation");
        close(box.getCenter().x, 1.5, "interpolated X relative to camera");
        close(box.getCenter().z, 3, "interpolated Z relative to camera");
        AABB later = StarMobLayout.box(scaled, current, new Vec3(9.75, 19.5, 29), camera);
        close(later.getCenter().x - box.getCenter().x, 0.25, "movement follows each partial frame");
        close(later.getCenter().z - box.getCenter().z, 1, "movement does not wait for target scans");
        check(StarMobLayout.box(scaled, current, new Vec3(Double.NaN, 0, 0), camera) == null, "invalid motion ignored");
        check(StarMobLayout.box(new AABB(0, 0, 0, 0, 1, 1), current, current, camera) == null, "zero-width box ignored");
        check(StarMobLayout.tagFits(new Vec3(10, 25, 30), scaled), "tag directly above scaled body");
        check(!StarMobLayout.tagFits(new Vec3(100, 25, 30), scaled), "wrong ID at distant body rejected");
        check(!StarMobLayout.tagFits(new Vec3(10, 40, 30), scaled), "wrong ID at different elevation rejected");
    }

    private static void close(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 0.000001, message);
    }

    private static Component star(String mob) {
        return Component.empty().append(Component.literal("✯ ").withStyle(ChatFormatting.GOLD))
            .append(Component.literal(mob).withStyle(ChatFormatting.RED));
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
