package com.peter.slate;

import com.peter.slate.core.config.ConfigMigration;
import com.peter.slate.general.chat.ChatMessages;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class BrandingChecks {
    public static void main(String[] args) throws Exception {
        Path config = Files.createTempDirectory("slate-migration-");
        try {
            Files.writeString(config.resolve("peterutils-sven.json"), "{\"padding\":0.3}");
            Files.writeString(config.resolve("peterutils-chat.json"), "old chat");
            Files.writeString(config.resolve("slate-chat.json"), "current chat");
            Files.createDirectories(config.resolve("peterutils/nested"));
            Files.writeString(config.resolve("peterutils/kicklist.json"), "{\"FnLover\":\"reason\"}");
            Files.writeString(config.resolve("peterutils/nested/other.json"), "nested");
            Files.writeString(config.resolve("unrelated.json"), "unchanged");
            ConfigMigration.migrate(config);
            check(Files.readString(config.resolve("slate-sven.json")).equals("{\"padding\":0.3}"), "copy settings bytes");
            check(Files.readString(config.resolve("slate-chat.json")).equals("current chat"), "keep newer settings");
            check(Files.readString(config.resolve("slate/kicklist.json")).contains("FnLover"), "copy kick list");
            check(Files.readString(config.resolve("slate/nested/other.json")).equals("nested"), "copy nested settings");
            Files.writeString(config.resolve("slate-sven.json"), "edited");
            ConfigMigration.migrate(config);
            check(Files.readString(config.resolve("slate-sven.json")).equals("edited"), "idempotent migration");
            check(Files.readString(config.resolve("peterutils-sven.json")).equals("{\"padding\":0.3}"), "keep original settings");
            check(Files.readString(config.resolve("unrelated.json")).equals("unchanged"), "leave other mods alone");
            ConfigMigration.migrate(config.resolve("missing"));
        } finally {
            try (var paths = Files.walk(config)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
        checkColors(ChatMessages.format("§c[slate] Something failed"), 0xFF5555);
        checkColors(ChatMessages.grey("§7[slate] Party scan queued."), 0xD3D3D3);
        check(ChatMessages.grey("1/7 (2.10s)").getString().equals("1/7 (2.10s)"), "keep timer chat unchanged");
        check(ChatMessages.format("[slate] Hello §aok").getString().equals("[slate] Hello ok"), "prefix spacing and legacy body formatting");
        System.out.println("Slate branding and config migration checks passed.");
    }

    private static void checkColors(net.minecraft.network.chat.Component component, int bodyColor) {
        List<Integer> colors = new ArrayList<>();
        component.visit((style, text) -> {
            for (int i = 0; i < text.length(); i++) colors.add(style.getColor() == null ? null : style.getColor().getValue());
            return Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        check(colors.get(0) == 0xFFFFFF && colors.get(6) == 0xFFFFFF, "white brackets");
        for (int i = 1; i <= 5; i++) check(colors.get(i) == 0x55AAFF, "light blue brand");
        check(colors.get(8) == bodyColor, "retain body color");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
