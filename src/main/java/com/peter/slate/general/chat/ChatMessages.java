package com.peter.slate.general.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.Style;
import net.minecraft.ChatFormatting;

public final class ChatMessages {
    public static final int BRAND_COLOR = 0x55AAFF;
    public static final int BRACKET_COLOR = 0xFF85C0;
    private ChatMessages() { }

    public static MutableComponent prefix() {
        return Component.empty()
            .append(Component.literal("[").withColor(BRACKET_COLOR))
            .append(Component.literal("slate").withColor(BRAND_COLOR))
            .append(Component.literal("]").withColor(BRACKET_COLOR))
            .append(Component.literal(" ").withColor(0xFFFFFF));
    }

    /** Keeps legacy message colors while giving the brand its own explicit style. */
    public static MutableComponent format(String message) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        int index = 0;
        while (index < message.length()) {
            if (message.charAt(index) == '§' && index + 1 < message.length()) {
                ChatFormatting code = ChatFormatting.getByCode(message.charAt(index + 1));
                if (code != null) style = style.applyLegacyFormat(code);
                index += 2;
            } else if (message.startsWith("[slate]", index)) {
                result.append(prefix());
                index += 7;
                if (index < message.length() && message.charAt(index) == ' ') index++;
            } else {
                result.append(Component.literal(String.valueOf(message.charAt(index++))).setStyle(style));
            }
        }
        return result;
    }

    public static MutableComponent grey(String message) {
        String plain = message.replaceAll("(?i)§[0-9a-fk-or]", "");
        boolean branded = plain.startsWith("[slate]");
        if (branded) plain = plain.substring(7).stripLeading();
        MutableComponent body = Component.literal(plain)
            .withStyle(style -> style.withColor(TextColor.fromRgb(0xD3D3D3)));
        return branded ? prefix().append(body) : body;
    }
}
