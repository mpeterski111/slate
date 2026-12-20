package com.peter.slate.dungeons.starmob;

/** Nearby fills stay faint so overlapping hitboxes cannot cover a fight with solid color. */
final class StarMobVisuals {
    private StarMobVisuals() { }

    static int fillColor(int rgb, int opacity, double distanceSquared) {
        if (!Double.isFinite(distanceSquared) || distanceSquared < 0) return 0;
        double fade = 0.15 + 0.85 * Math.clamp((Math.sqrt(distanceSquared) - 2) / 10, 0, 1);
        int alpha = (int) Math.round(Math.clamp(opacity, 0, 40) * fade * 255 / 100);
        return alpha == 0 ? 0 : alpha << 24 | rgb & 0xFFFFFF;
    }
}
