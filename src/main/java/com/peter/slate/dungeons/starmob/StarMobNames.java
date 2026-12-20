package com.peter.slate.dungeons.starmob;

import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.regex.Pattern;

/** Star detection and mob categories adapted from Blade Addons' MobHighlight (CC0-1.0). */
public final class StarMobNames {
    public enum Kind { STAR, TANK, MINI, FEL }
    private static final Pattern SHADOW_ASSASSIN = Pattern.compile(
        "^(?:\\[Lv\\d+]\\s*)?(?:✯\\s*)?Shadow Assassin(?:\\s+\\d[\\d.,/kmb]*\\s*❤)?$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");

    private StarMobNames() { }

    public static Kind classify(Component name) {
        if (name == null) return null;
        if (isShadowAssassin(name.getString())) return Kind.MINI;
        if (!name.getString().contains("✯")) return null;
        String text = name.getString();
        if (text.contains("Fel")) return Kind.FEL;
        if (text.contains("Lost Adventurer") || text.contains("Angry Archaeologist")
            || text.contains("Frozen Adventurer") || text.contains("Shadow Assassin")
            || text.contains("King Midas")) return Kind.MINI;
        if (text.contains("Zombie Commander") || text.contains("Zombie Lord")
            || text.contains("Skeleton Lord") || text.contains("Withermancer")
            || text.contains("Super Archer")) return Kind.TANK;
        return Kind.STAR;
    }

    static boolean isShadowAssassin(String name) {
        return name != null && SHADOW_ASSASSIN.matcher(FORMATTING.matcher(name).replaceAll("").strip()).matches();
    }

    public static int bodyId(int tagId, String name) {
        return tagId - (name.toLowerCase(Locale.ROOT).contains("withermancer") ? 3 : 1);
    }
}
