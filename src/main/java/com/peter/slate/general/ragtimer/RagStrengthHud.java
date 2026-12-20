package com.peter.slate.general.ragtimer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A separately positioned strength title; it never changes the countdown's layout. */
public final class RagStrengthHud {
    public static final String PREVIEW = "855 strength";
    public record Bounds(int x, int y, int width, int height, float scale) { }

    private RagStrengthHud() { }

    public static Bounds bounds(Font font, String text, int width, int height) {
        return layout(width, height, font.width(text), font.lineHeight, RagTimerConfig.get());
    }

    static Bounds layout(int width, int height, int textWidth, int lineHeight, RagTimerConfig config) {
        if (width <= 0 || height <= 0 || lineHeight <= 0) return new Bounds(0, 0, 0, 0, 0);
        double requested = Double.isFinite(config.strengthTitleScale) ? Math.clamp(config.strengthTitleScale, 0.5, 8) : 2;
        float scale = (float) Math.min(requested, Math.min(Math.max(1, width - 8) / (double) Math.max(1, textWidth),
            Math.max(1, height - 8) / (double) lineHeight));
        int w = Math.min(width, (int) Math.ceil(textWidth * scale));
        int h = Math.min(height, (int) Math.ceil(lineHeight * scale));
        int x = config.strengthHudX < 0 ? (width - w) / 2 : config.strengthHudX;
        int y = config.strengthHudY < 0 ? (height - h) / 2 : config.strengthHudY;
        return new Bounds(Math.clamp(x, 0, width - w), Math.clamp(y, 0, height - h), w, h, scale);
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, String text, int width, int height) {
        var box = bounds(font, text, width, height);
        if (box.scale <= 0) return;
        graphics.pose().pushMatrix();
        graphics.pose().translate(box.x, box.y);
        graphics.pose().scale(box.scale, box.scale);
        graphics.text(font, text, 0, 0, 0xFF000000 | RagTimerConfig.get().strengthTitleRgb, true);
        graphics.pose().popMatrix();
    }
}
