package com.peter.slate.general.ragtimer;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Noamm's Ragnarock calculation: round the tooltip's total weapon Strength times 1.5. */
final class RagStrength {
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
        if (text == null || text.isBlank()) text = "Rag Casted";
        if (strength < 0) return text;
        return text + " (+" + String.format(Locale.ROOT, "%,d", strength) + " Strength)";
    }
}
