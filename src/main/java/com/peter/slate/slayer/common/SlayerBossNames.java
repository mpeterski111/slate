package com.peter.slate.slayer.common;

import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlayerBossNames {
    public enum Family { ZOMBIE, SPIDER, WOLF, ENDERMAN, BLAZE, VAMPIRE }
    private record Name(Pattern pattern, Family family) { }
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern RANK = Pattern.compile("\\[[^\\]]*]");
    private static final Pattern OWNER = Pattern.compile(
        "(?i)(?:spawned by:?\\s+([a-z0-9_]{1,16})\\b|\\b([a-z0-9_]{1,16})(?:'s|')\\s+slayer boss\\b)");
    private static final List<Name> NAMES = List.of(
        name("Revenant Horror", Family.ZOMBIE), name("Atoned Horror", Family.ZOMBIE),
        name("Tarantula Broodfather", Family.SPIDER), name("Primordial Broodfather", Family.SPIDER),
        name("Sven Packmaster", Family.WOLF), name("Packmaster Soul", Family.WOLF),
        name("Voidgloom Seraph", Family.ENDERMAN), name("Inferno Demonlord", Family.BLAZE),
        name("Riftstalker Bloodfiend", Family.VAMPIRE));

    private SlayerBossNames() { }

    private static Name name(String name, Family family) {
        return new Name(Pattern.compile("(?i)\\b" + Pattern.quote(name) + "(?=[^a-z]|$)"), family);
    }

    public static String plain(Component name) {
        return name == null ? "" : FORMATTING.matcher(name.getString()).replaceAll("").replace('’', '\'').strip();
    }

    public static Family classify(Component name) {
        String text = plain(name);
        for (Name entry : NAMES) if (entry.pattern.matcher(text).find()) return entry.family;
        return null;
    }

    public static String owner(Component name) {
        var match = OWNER.matcher(RANK.matcher(plain(name)).replaceAll(""));
        return match.find() ? (match.group(1) == null ? match.group(2) : match.group(1)).toLowerCase(Locale.ROOT) : null;
    }

    public static boolean bodyType(Family family, String type) {
        return switch (family) {
            case ZOMBIE -> type.equals("zombie") || type.equals("zombie_villager") || type.equals("husk");
            case SPIDER -> type.equals("spider") || type.equals("cave_spider");
            case WOLF -> type.equals("wolf");
            case ENDERMAN -> type.equals("enderman");
            case BLAZE -> type.equals("blaze");
            case VAMPIRE -> type.equals("player") || type.equals("zombie");
        };
    }
}
