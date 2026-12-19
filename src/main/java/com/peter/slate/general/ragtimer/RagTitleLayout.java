package com.peter.slate.general.ragtimer;

/** Fits each line separately and keeps cast-title changes out of timer placement. */
final class RagTitleLayout {
    record Line(float scale, float y) { }
    record Layout(Line timer, Line cast) { }

    private RagTitleLayout() { }

    static Layout layout(int width, int height, int lineHeight, int timerWidth, int castWidth,
                         double timerScale, double castScale, double verticalPercent) {
        if (width <= 0 || height <= 0 || lineHeight <= 0) return new Layout(null, null);
        float margin = Math.min(4, height / 4f);
        float scale = fit(width, height - 2 * margin, lineHeight, timerWidth, timerScale);
        float halfTimer = lineHeight * scale / 2;
        float timerY = (float) Math.clamp(height * verticalPercent / 100,
            margin + halfTimer, height - margin - halfTimer);
        var timer = new Line(scale, timerY);
        if (castWidth <= 0) return new Layout(timer, null);

        float alertScale = fit(width, height - 2 * margin, lineHeight, castWidth, castScale);
        float gap = Math.min(4, height / 16f);
        float above = timerY - halfTimer - gap - margin;
        float below = height - margin - timerY - halfTimer - gap;
        boolean useAbove = lineHeight * alertScale <= above || above >= below;
        float available = useAbove ? above : below;
        if (available <= 0) return new Layout(timer, null);
        alertScale = Math.min(alertScale, available / lineHeight);
        float alertY = useAbove ? timerY - halfTimer - gap - lineHeight * alertScale / 2
            : timerY + halfTimer + gap + lineHeight * alertScale / 2;
        return new Layout(timer, new Line(alertScale, alertY));
    }

    private static float fit(int width, float height, int lineHeight, int textWidth, double requested) {
        double scale = Double.isFinite(requested) ? Math.max(0, requested) : 2;
        return (float) Math.min(scale, Math.min(Math.max(1, width - 16) / (double) Math.max(1, textWidth), height / lineHeight));
    }
}
