package com.peter.slate.slayer.bossesp;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.slate.core.ui.screens.CpsColorPickerScreen;
import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.core.compat.MinecraftVersionCompat;
import com.peter.slate.dungeons.starmob.StarMobBoxes;
import com.peter.slate.dungeons.starmob.StarMobRenderTypes;
import com.peter.slate.general.input.ToggleKey;
import com.peter.slate.general.notifications.ToggleNotifications;
import com.peter.slate.slayer.common.SlayerBossNames;
import com.peter.slate.slayer.common.SlayerHighlightStyle;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Plain body highlights: no possession, phase or attack prediction. */
public final class SlayerBossEsp {
    private record Target(LivingEntity body, LivingEntity tag, SlayerBossNames.Family family) { }
    private static ClientLevel level;
    private static List<Target> targets = List.of();
    private static int scanTick;

    private SlayerBossEsp() { }

    public static void register() {
        var key = new ToggleKey();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var config = BossEspConfig.get();
            boolean down = config.toggleKeyCode != -1 && MinecraftVersionCompat.isKeyDown(client, config.toggleKeyCode);
            if (key.update(down, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                setEnabled(!config.enabled);
                if (client.player != null) ToggleNotifications.toggle("Slayer Boss ESP", config.enabled);
            }
            tick(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        LevelRenderEvents.COLLECT_SUBMITS.register(SlayerBossEsp::render);
    }

    public static void setEnabled(boolean enabled) {
        BossEspConfig.get().enabled = enabled;
        BossEspConfig.get().save();
        reset();
    }

    private static void reset() { targets = List.of(); level = null; scanTick = 0; }

    private static boolean active(Minecraft client) {
        if (!BossEspConfig.get().enabled || client.player == null || client.level == null || !client.player.isAlive()) return false;
        var sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return sidebar != null && SlayerBossNames.plain(sidebar.getDisplayName()).toUpperCase(Locale.ROOT).contains("SKYBLOCK");
    }

    private static boolean body(Minecraft client, LivingEntity entity) {
        return entity != client.player && !(entity instanceof ArmorStand) && entity.isAlive() && !entity.isRemoved()
            && (!(entity instanceof Player player) || (client.getConnection() != null
                && client.getConnection().getPlayerInfo(player.getUUID()) == null));
    }

    private static boolean family(LivingEntity entity, SlayerBossNames.Family family) {
        return SlayerBossNames.bodyType(family, BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath());
    }

    private static Vec3 namePosition(LivingEntity entity) {
        if (entity instanceof ArmorStand) return entity.position();
        var box = entity.getBoundingBox();
        return new Vec3(box.getCenter().x, box.maxY, box.getCenter().z);
    }

    private static void tick(Minecraft client) {
        if (client.level != level) { reset(); level = client.level; }
        if (!active(client)) { targets = List.of(); scanTick = 0; return; }
        if (scanTick++ % 4 != 0) return;
        var config = BossEspConfig.get();
        var nearby = client.level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(config.range),
            entity -> !entity.isRemoved() && entity.isAlive());
        var bodies = nearby.stream().filter(entity -> body(client, entity)).toList();
        var owners = nearby.stream().filter(LivingEntity::hasCustomName)
            .map(entity -> new BossAssociation.Owner(namePosition(entity), SlayerBossNames.owner(entity.getCustomName())))
            .filter(owner -> owner.name() != null).toList();
        Map<Integer, Target> found = new HashMap<>();
        for (var tag : nearby) {
            if (!tag.hasCustomName()) continue;
            var kind = SlayerBossNames.classify(tag.getCustomName());
            if (kind == null) continue;
            Vec3 position = namePosition(tag);
            if (config.onlyYourBoss && !BossAssociation.owned(position, owners, client.player.getGameProfile().name())) continue;
            if (body(client, tag) && family(tag, kind)) {
                found.put(tag.getId(), new Target(tag, tag, kind));
                continue;
            }
            if (!(tag instanceof ArmorStand)) continue;
            var candidates = bodies.stream().filter(entity -> family(entity, kind))
                .map(entity -> new BossAssociation.Body(entity.getId(), entity.getBoundingBox())).toList();
            int id = BossAssociation.body(position, candidates);
            bodies.stream().filter(entity -> entity.getId() == id).findFirst()
                .ifPresent(entity -> found.put(id, new Target(entity, tag, kind)));
        }
        targets = List.copyOf(found.values());
    }

    private static void render(LevelRenderContext context) {
        var client = Minecraft.getInstance();
        if (!active(client) || client.level != level || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        var config = BossEspConfig.get();
        var style = SlayerHighlightStyle.from(config.style);
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (var target : targets) {
            var entity = target.body;
            if (!body(client, entity) || target.tag.isRemoved() || !target.tag.isAlive()
                || SlayerBossNames.classify(target.tag.getCustomName()) != target.family
                || entity.distanceToSqr(client.player) > config.range * config.range) continue;
            var box = entity.getBoundingBox().move(entity.getPosition(partial).subtract(entity.position())).inflate(config.boxPadding)
                .move(-camera.pos.x, -camera.pos.y, -camera.pos.z);
            if (style.filled && config.fillOpacity > 0) {
                int color = SlayerHighlightStyle.fillColor(config.colorRgb, config.fillOpacity);
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), StarMobRenderTypes.FILLED,
                    (matrix, vertices) -> StarMobBoxes.fillVisible(matrix, vertices, box, color));
            }
            if (style.outline) context.submitNodeCollector().submitCustomGeometry(context.poseStack(), StarMobRenderTypes.OUTLINE,
                (matrix, vertices) -> {
                    StarMobBoxes.outline(matrix, vertices, box, 0xFF000000, (float) config.lineWidth + 2);
                    StarMobBoxes.outline(matrix, vertices, box, 0xFF000000 | config.colorRgb, (float) config.lineWidth);
                });
        }
    }

    public static GuiModule module(Screen parent) {
        var config = BossEspConfig.get();
        var module = new GuiModule("slayer-boss-esp", "Slayer Boss ESP", "Highlights slayer bosses through walls without phase tracking.",
            "Slayer", false, () -> config.enabled, SlayerBossEsp::setEnabled);
        module.add(new GuiSetting.Toggle("own", "Only your boss", () -> config.onlyYourBoss,
            value -> { config.onlyYourBoss = value; config.save(); targets = List.of(); scanTick = 0; }));
        module.add(new GuiSetting.Mode("style", "Style", SlayerHighlightStyle.LABELS, () -> config.style,
            value -> { config.style = value; config.save(); }));
        module.add(new GuiSetting.Color("color", "Color", () -> 0xFF000000 | config.colorRgb,
            color -> { config.colorRgb = color & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Slayer Boss Color", () -> config.colorRgb, color -> config.colorRgb = color & 0xFFFFFF, config::save))));
        module.add(new GuiSetting.Number("opacity", "Fill opacity", 0, 100, true, "%", () -> config.fillOpacity,
            value -> { config.fillOpacity = value; config.save(); }).visibleWhen(() -> SlayerHighlightStyle.from(config.style).filled));
        module.add(new GuiSetting.Number("width", "Outline width", 1, 10, false, "", () -> config.lineWidth,
            value -> { config.lineWidth = value; config.save(); }).visibleWhen(() -> SlayerHighlightStyle.from(config.style).outline));
        module.add(new GuiSetting.Number("range", "Range", 16, 128, true, " blocks", () -> config.range,
            value -> { config.range = value; config.save(); }));
        module.add(new GuiSetting.Number("padding", "Box padding", 0.04, 0.5, false, " blocks", () -> config.boxPadding,
            value -> { config.boxPadding = value; config.save(); }));
        module.add(new GuiSetting.Keybind("keybind", "Keybind", () -> config.toggleKeyCode == -1 ? 0 : config.toggleKeyCode,
            value -> { config.toggleKeyCode = value == 0 ? -1 : value; config.save(); }));
        return module;
    }
}
