package com.peter.slate.slayer.sven;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import java.util.Optional;

final class SvenShurikenCues {
    private SvenShurikenCues() { }

    static boolean item(CompoundTag data) {
        if (data == null) return false;
        return data.getString("id").orElseGet(() -> data.getCompound("ExtraAttributes")
            .flatMap(extra -> extra.getString("id")).orElse("")).equals("FAKE_SHURIKEN");
    }

    static boolean marker(Component name) {
        if (name == null) return false;
        if (name.getString().contains("§b✯")) return true;
        return name.visit((style, text) -> style.getColor() != null && style.getColor().getValue() == 0x55FFFF
            && text.contains("✯") ? Optional.of(true) : Optional.<Boolean>empty(), Style.EMPTY).orElse(false);
    }
}
