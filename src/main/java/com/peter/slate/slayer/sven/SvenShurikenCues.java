package com.peter.slate.slayer.sven;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import java.util.Optional;

final class SvenShurikenCues {
    private SvenShurikenCues() { }

    static boolean marker(Component name) {
        if (name == null) return false;
        if (marker(name.getString(), Style.EMPTY)) return true;
        return name.visit((style, text) -> marker(text, style)
            ? Optional.of(true) : Optional.<Boolean>empty(), Style.EMPTY).orElse(false);
    }

    private static boolean marker(String text, Style style) {
        for (int i = 0; i < text.length(); i++) {
            char symbol = text.charAt(i);
            if (symbol == '§' && i + 1 < text.length()) {
                var format = ChatFormatting.getByCode(Character.toLowerCase(text.charAt(++i)));
                if (format != null) style = style.applyLegacyFormat(format);
            } else if (style.getColor() != null && style.getColor().getValue() == 0x55FFFF
                && (symbol == '✯' || symbol == '\uE01A')) {
                // The current Hypixel font renders MAGIC_FIND from its stats sprite.
                return true;
            }
        }
        return false;
    }
}
