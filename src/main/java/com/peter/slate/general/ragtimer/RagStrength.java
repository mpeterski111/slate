package com.peter.slate.general.ragtimer;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Noamm's Ragnarock calculation: round the tooltip's total weapon Strength times 1.5. */
final class RagStrength {
    static final String CAST_TEXT = "Your ragnarock casted for";
    private static final Pattern STAT = Pattern.compile(
        "^Strength:\\s*\\+((?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)(?:\\.[0-9]+)?)(?=\\s|$)");

    private RagStrength() { }

    static int gained(List<String> lore) {
        if (lore == null) return -1;
        for (String line : lore) {
            var match = STAT.matcher(RagCues.plain(line));
            if (!match.find()) continue;
            try {
                double bonus = Double.parseDouble(match.group(1).replace(",", "")) * 1.5;
                if (!Double.isFinite(bonus) || bonus > Integer.MAX_VALUE) return -1;
                return (int) Math.round(bonus);
            } catch (NumberFormatException error) { return -1; }
        }
        return -1;
    }

    static String message(String text, int strength) {
        text = castText(text);
        if (strength < 0) return text.equals(CAST_TEXT) ? "Your ragnarock casted" : text;
        return text + " " + amount(strength);
    }

    static String castText(String text) {
        String plain = RagCues.plain(text);
        String legacy = plain.replaceAll("[^A-Za-z]", "").toLowerCase(Locale.ROOT);
        return plain.isBlank() || legacy.equals("ragcasted") || legacy.equals("ragnarockcasted") ? CAST_TEXT : plain;
    }

    static String amount(int strength) {
        return strength < 0 ? null : String.format(Locale.ROOT, "%,d strength", strength);
    }
}
