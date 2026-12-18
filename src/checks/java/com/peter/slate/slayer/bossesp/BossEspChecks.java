package com.peter.slate.slayer.bossesp;

import com.google.gson.Gson;
import com.peter.slate.slayer.common.SlayerBossNames;
import com.peter.slate.slayer.common.SlayerBossNames.Family;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class BossEspChecks {
    public static void main(String[] args) {
        names(Family.ZOMBIE, "zombie", "Revenant Horror", "Atoned Horror");
        names(Family.SPIDER, "spider", "Tarantula Broodfather", "Primordial Broodfather");
        names(Family.WOLF, "wolf", "Sven Packmaster", "Packmaster Soul");
        names(Family.ENDERMAN, "enderman", "Voidgloom Seraph");
        names(Family.BLAZE, "blaze", "Inferno Demonlord");
        names(Family.VAMPIRE, "player", "Riftstalker Bloodfiend");
        for (String text : List.of("Restless Spirit", "Ranger Wolf", "Sven Alpha", "Voidling Radical", "SLAYER BOSS", "Revenant Horrorish"))
            check(SlayerBossNames.classify(Component.literal(text)) == null, "unrelated entity: " + text);
        check(SlayerBossNames.classify(null) == null, "missing name");
        check("fnlover".equals(SlayerBossNames.owner(Component.literal("§eSpawned by: [MVP+] FnLover"))), "ranked owner");
        check("fnlover".equals(SlayerBossNames.owner(Component.literal("FnLover’s SLAYER BOSS"))), "modern boss owner");
        check(SlayerBossNames.owner(Component.literal("Sven Packmaster")) == null, "boss label is not ownership");

        var wolf = new BossAssociation.Body(1, new AABB(-0.3, 0, -0.3, 0.3, 0.9, 0.3));
        Vec3 tag = new Vec3(0, 1.6, 0);
        check(BossAssociation.body(tag, List.of(wolf)) == 1, "wolf nameplate");
        var large = new BossAssociation.Body(2, new AABB(-1, 0, -1, 1, 4.5, 1));
        check(BossAssociation.body(new Vec3(0, 5, 0), List.of(large)) == 2, "scaled boss uses runtime bounds");
        check(BossAssociation.body(new Vec3(0, 10, 0), List.of(wolf)) == -1, "wrong floor");
        check(BossAssociation.body(new Vec3(0, -2, 0), List.of(wolf)) == -1, "tag below body");
        check(BossAssociation.body(new Vec3(5, 1.6, 0), List.of(wolf)) == -1, "distant body");
        check(BossAssociation.body(tag, List.of(wolf, new BossAssociation.Body(3, wolf.bounds().move(0.03, 0, 0)))) == -1,
            "overlap cannot pick an arbitrary wolf");
        check(BossAssociation.body(tag, List.of()) == -1, "removed body");
        check(BossAssociation.body(new Vec3(Double.NaN, 0, 0), List.of(wolf)) == -1, "invalid position");
        var mine = new BossAssociation.Owner(tag.add(0, 0.4, 0), "FnLover");
        var other = new BossAssociation.Owner(tag.add(0, 0.5, 0), "someone_else");
        check(BossAssociation.owned(tag, List.of(mine), "fnlover"), "own boss");
        check(!BossAssociation.owned(tag, List.of(other), "fnlover"), "foreign boss");
        check(!BossAssociation.owned(tag, List.of(mine, other), "fnlover"), "ambiguous ownership");
        check(!BossAssociation.owned(tag, List.of(), "fnlover"), "unknown owner is not own boss");
        check(!BossAssociation.owned(tag, List.of(new BossAssociation.Owner(tag.add(8, 0, 0), "fnlover")), "fnlover"), "far owner");
        check(!BossAssociation.owned(tag, List.of(new BossAssociation.Owner(tag.add(0, 8, 0), "fnlover")), "fnlover"), "owner on another floor");

        var config = new Gson().fromJson("{\"style\":null,\"range\":999,\"fillOpacity\":-2,\"lineWidth\":0,\"boxPadding\":99,\"colorRgb\":-1}", BossEspConfig.class);
        config.normalize();
        check(config.onlyYourBoss && !config.enabled, "new module defaults");
        check("Outline".equals(config.style) && config.range == 128 && config.fillOpacity == 0 && config.lineWidth == 1
            && config.boxPadding == 0.5 && config.colorRgb == 0xFFFFFF, "config bounds");
        config.range = Double.NaN;
        config.fillOpacity = Double.POSITIVE_INFINITY;
        config.boxPadding = Double.NaN;
        config.normalize();
        check(config.range == 64 && config.fillOpacity == 25 && config.boxPadding == 0.18, "nonfinite defaults");
        System.out.println("Slayer boss names, ownership, scaled body association and settings checks passed.");
    }

    private static void names(Family family, String type, String... names) {
        for (String name : names) {
            check(SlayerBossNames.classify(Component.literal("§8[Lv512] §c" + name + " §a48M/60M❤")) == family, name);
            check(SlayerBossNames.bodyType(family, type), "body type: " + name);
            check(!SlayerBossNames.bodyType(family, "armor_stand"), "never render nameplate: " + name);
            if (family != Family.VAMPIRE) check(!SlayerBossNames.bodyType(family, "player"), "exclude player body: " + name);
        }
    }

    private static void check(boolean valid, String message) { if (!valid) throw new AssertionError(message); }
}
