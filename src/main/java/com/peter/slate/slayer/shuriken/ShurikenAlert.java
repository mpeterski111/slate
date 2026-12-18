package com.peter.slate.slayer.shuriken;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.slate.core.ui.screens.CpsColorPickerScreen;
import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.core.ui.screens.SlateHudScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.scores.DisplaySlot;
import java.util.Locale;

public final class ShurikenAlert {
    private static final ShurikenState STATE = new ShurikenState(System::nanoTime);
    private static ClientLevel level;
    private static ArmorStand tracked;
    private static boolean owned;
    private static int tick;
    private ShurikenAlert() { }

    public static void register() {
        ShurikenConfig.get(); // Migrate before Sven's unrelated preferences can be saved.
        ClientTickEvents.END_CLIENT_TICK.register(ShurikenAlert::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { clear(); level = null; });
    }

    private static void clear() { STATE.clear(); tracked = null; owned = false; tick = 0; }

    private static boolean active(Minecraft client) {
        if (!ShurikenConfig.get().enabled || client.level == null || client.player == null || client.player.isDeadOrDying()) return false;
        var sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return sidebar != null && ShurikenTargets.plain(sidebar.getDisplayName()).toUpperCase(Locale.ROOT).contains("SKYBLOCK");
    }

    private static void tick(Minecraft client) {
        if (client.level != level) { clear(); level = client.level; }
        if (!active(client)) { clear(); return; }
        if (tracked != null && (tracked.isRemoved() || tracked.distanceToSqr(client.player) > 64 * 64)) clear();
        if (tick++ % 4 != 0) return;
        var tags = client.level.getEntitiesOfClass(ArmorStand.class, client.player.getBoundingBox().inflate(64),
            tag -> tag.hasCustomName() && !tag.isRemoved());
        var snapshots = tags.stream().map(tag -> new ShurikenTargets.Tag(tag.getId(), tag.position(), tag.getCustomName())).toList();
        var boss = ShurikenTargets.find(snapshots, client.player.getGameProfile().name());
        owned = boss != null;
        if (boss == null) return;
        tracked = tags.stream().filter(tag -> tag.getId() == boss.id()).findFirst().orElse(null);
        STATE.update(boss.id(), boss.marked());
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        var config = ShurikenConfig.get();
        if (!active(client) || client.level != level || !owned || tracked == null || tracked.isRemoved() || !STATE.visible()
            || MinecraftGuiAccess.hudHidden(client) || MinecraftGuiAccess.screen(client) instanceof SlateHudScreen
            || config.text == null || config.text.isBlank()) return;
        float scale = (float) Math.min(config.scale,
            Math.max(1, graphics.guiWidth() - 16) / (double) Math.max(1, client.font.width(config.text)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2f, graphics.guiHeight() * 0.3f);
        graphics.pose().scale(scale, scale);
        graphics.text(client.font, config.text, -client.font.width(config.text) / 2, -client.font.lineHeight / 2,
            0xFF000000 | config.colorRgb, true);
        graphics.pose().popMatrix();
    }

    public static GuiModule module(Screen parent) {
        var config = ShurikenConfig.get();
        var module = new GuiModule("shuriken-alert", "Shuriken Alert", "Shows when your own slayer boss has the blue Shuriken marker.",
            "Slayer", false, () -> config.enabled, enabled -> { config.enabled = enabled; config.save(); clear(); });
        module.add(new GuiSetting.Text("text", "Shuriken text", false, 160, () -> config.text,
            value -> { config.text = value; config.save(); }));
        module.add(new GuiSetting.Number("scale", "Title size", 0.5, 4, false, "x", () -> config.scale,
            value -> { config.scale = value; config.save(); }));
        module.add(new GuiSetting.Color("color", "Title color", () -> 0xFF000000 | config.colorRgb,
            value -> { config.colorRgb = value & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Shuriken Title Color", () -> config.colorRgb, value -> config.colorRgb = value & 0xFFFFFF, config::save))));
        return module;
    }
}
