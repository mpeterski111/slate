package com.peter.slate.general.ragtimer;

import net.minecraft.nbt.CompoundTag;
import java.util.regex.Pattern;

final class RagCues {
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern CANCEL = Pattern.compile("Ragnarock was cancelled due to (?:being hit|taking damage)!");
    private static final Pattern USED = Pattern.compile("(?:^|\\s)Used Ragnarock(?: Axe)?!(?=\\s|$)");
    private static final Pattern MANA_USE = Pattern.compile("(?:^|\\s)-[0-9,]+ Mana \\(Ragnarock(?: Axe)?\\)(?=\\s|$)");
    private static final Pattern CHANNEL = Pattern.compile("(?:^|\\s)CASTING IN ([0-3](?:\\.\\d+)?)s?(?=\\s|$)");

    private RagCues() { }

    static String plain(String message) { return message == null ? "" : FORMATTING.matcher(message).replaceAll("").strip(); }

    static boolean item(CompoundTag tag) {
        if (tag == null) return false;
        String id = tag.getString("id").orElseGet(() -> tag.getCompound("ExtraAttributes")
            .flatMap(extra -> extra.getString("id")).orElse(""));
        return id.equals("RAGNAROCK_AXE");
    }

    static boolean used(String message, boolean overlay) {
        String text = plain(message);
        return overlay ? USED.matcher(text).find() || MANA_USE.matcher(text).find()
            : text.matches("Used Ragnarock(?: Axe)?!(?: \\([0-9,]+ Mana\\))?");
    }

    static double channelSeconds(String message, boolean overlay) {
        if (!overlay) return -1;
        var match = CHANNEL.matcher(plain(message));
        if (!match.find()) return -1;
        double seconds = Double.parseDouble(match.group(1));
        return seconds >= 0 && seconds <= 3 ? seconds : -1;
    }

    static boolean hypixelCastSound(String sound) {
        return "hypixel_skyblock:mob.wolf_howl1".equals(sound)
            || "hypixel_skyblock:mob.wolf_howl2".equals(sound);
    }

    static boolean cancelled(String message) { return CANCEL.matcher(plain(message)).matches(); }

    static boolean failed(String message) {
        String text = plain(message);
        return text.startsWith("This ability is on cooldown") || text.equals("You do not have enough mana to do this!")
            || text.equals("Not enough mana!");
    }

    static boolean castSound(boolean wolfDeath, float pitch, double distanceSquared) {
        return wolfDeath && Float.isFinite(pitch) && Math.abs(pitch - 1.4920635f) < 0.0001f
            && Double.isFinite(distanceSquared) && distanceSquared >= 0 && distanceSquared <= 2.5 * 2.5;
    }
}
