package com.peter.slate.general.ragtimer;

/** Fits the countdown without involving the chat-only cast message. */
final class RagTitleLayout {
    record Line(float scale, float y) { }

    private RagTitleLayout() { }

    static Line timer(int width, int height, int lineHeight, int timerWidth, double timerScale, double verticalPercent) {
        if (width <= 0 || height <= 0 || lineHeight <= 0) return null;
        float margin = Math.min(4, height / 4f);
        float scale = fit(width, height - 2 * margin, lineHeight, timerWidth, timerScale);
        float halfTimer = lineHeight * scale / 2;
        float timerY = (float) Math.clamp(height * verticalPercent / 100,
            margin + halfTimer, height - margin - halfTimer);
        return new Line(scale, timerY);
    }

    private static float fit(int width, float height, int lineHeight, int textWidth, double requested) {
        double scale = Double.isFinite(requested) ? Math.max(0, requested) : 2;
        return (float) Math.min(scale, Math.min(Math.max(1, width - 16) / (double) Math.max(1, textWidth), height / lineHeight));
    }
}
