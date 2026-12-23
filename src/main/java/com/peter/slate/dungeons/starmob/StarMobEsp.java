package com.peter.slate.dungeons.starmob;

import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.core.bootstrap.SlateClient;
import com.peter.slate.dungeons.highlight.HighlightRooms;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Blade's name-tag/body association, rendered as boxes without changing entity glow. */
public final class StarMobEsp {
    private record Target(LivingEntity entity, ArmorStand tag, StarMobNames.Kind kind, boolean shadowAssassin) { }
    private record Observation(ArmorStand tag, StarMobNames.Kind kind, boolean shadowAssassin) { }
    private record Box(AABB bounds, int rgb, int fillColor) { }

    private static final Map<Integer, ArmorStand> tags = new HashMap<>();
    private static final Map<Integer, LivingEntity> bodies = new HashMap<>();
    private static Map<Integer, Integer> bindings = Map.of();
    private static final HighlightRooms ROOMS = new HighlightRooms();
    private static final StarMobScope SCOPE = new StarMobScope();
    private static HighlightRooms.Context room;
    private static HighlightRooms.Cell playerCell;
    private static ClientLevel level;
    private static List<Target> targets = List.of();
    private static int tick;
    private static boolean active;

    private StarMobEsp() { }

    public static void register() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            syncLevel(world);
            if (entity instanceof ArmorStand stand) tags.put(stand.getId(), stand);
            else if (entity instanceof LivingEntity living) bodies.put(living.getId(), living);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world != level) return;
            tags.remove(entity.getId());
            bodies.remove(entity.getId());
            targets = targets.stream().filter(target -> target.entity != entity && target.tag != entity).toList();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> syncLevel(null));
        ClientTickEvents.END_CLIENT_TICK.register(StarMobEsp::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(StarMobEsp::render);
    }

    public static void setEnabled(boolean enabled) {
        StarMobConfig.get().enabled = enabled;
        StarMobConfig.get().save();
        targets = List.of();
        bindings = Map.of();
        active = false;
        room = null;
        playerCell = null;
    }

    private static void syncLevel(ClientLevel world) {
        if (world == level) return;
        level = world;
        tags.clear();
        bodies.clear();
        bindings = Map.of();
        targets = List.of();
        tick = 0;
        active = false;
        room = null;
        playerCell = null;
        ROOMS.reset();
        SCOPE.reset();
    }

    private static boolean canRender(Minecraft client) {
        return StarMobConfig.get().enabled && client.level != null && client.player != null
            && SlateClient.isInDungeon(client) && SCOPE.allows(SlateClient.isBossStarted(), room, client.player.position())
            && !client.player.hasEffect(MobEffects.BLINDNESS);
    }

    private static void tick(Minecraft client) {
        syncLevel(client.level);
        // Observe entry even while disabled so toggling ESP cannot reactivate it in a boss arena.
        SCOPE.observe(SlateClient.isInDungeon(client), room,
            client.player == null ? null : client.player.position());
        if (!canRender(client)) {
            targets = List.of();
            bindings = Map.of();
            active = false;
            return;
        }
        // Room identification is slower work; live entity/name matching still runs every tick.
        var cell = HighlightRooms.Cell.at(client.player.getX(), client.player.getZ());
        if (!active || !cell.equals(playerCell) || tick++ % 10 == 0) {
            playerCell = cell;
            room = ROOMS.currentArea(client);
        }
        active = true;
        var playerPosition = client.player.position();
        int range = StarMobConfig.get().range;
        Map<Integer, Target> found = new HashMap<>();
        Map<Integer, LivingEntity> nearby = new HashMap<>();
        List<StarMobAssociation.Body> bodySnapshots = new ArrayList<>();
        for (var body : bodies.values()) {
            if (!isBody(client, body) || !StarMobScope.visible(room, playerPosition, body.position(), range)) continue;
            nearby.put(body.getId(), body);
            bodySnapshots.add(new StarMobAssociation.Body(body.getId(), body.getBoundingBox()));
            var kind = directKind(body);
            if (kind != null) found.put(body.getId(), new Target(body, null, kind, isShadowAssassin(body)));
        }
        Map<Integer, Observation> observations = new HashMap<>();
        List<StarMobAssociation.Tag> tagSnapshots = new ArrayList<>();
        for (ArmorStand tag : tags.values()) {
            if (tag.isRemoved()) continue;
            double dx = tag.getX() - playerPosition.x, dz = tag.getZ() - playerPosition.z;
            if (dx * dx + dz * dz > (range + 4.0) * (range + 4.0)) continue;
            StarMobNames.Kind kind = StarMobNames.classify(tag.getCustomName());
            if (kind == null) continue;
            String name = tag.getCustomName().getString();
            observations.put(tag.getId(), new Observation(tag, kind, StarMobNames.isShadowAssassin(name)));
            // Marker, small and normal armor stands place their text at different heights.
            var attachment = tag.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, tag.getYRot());
            var labelPosition = attachment == null ? tag.position() : tag.position().add(attachment);
            tagSnapshots.add(new StarMobAssociation.Tag(tag.getId(), labelPosition, StarMobNames.bodyId(tag.getId(), name)));
        }
        bindings = StarMobAssociation.match(tagSnapshots, bodySnapshots, bindings);
        for (var binding : bindings.entrySet()) {
            var tag = observations.get(binding.getKey());
            var body = nearby.get(binding.getValue());
            found.putIfAbsent(body.getId(), new Target(body, tag.tag, tag.kind, tag.shadowAssassin));
        }
        targets = List.copyOf(found.values());
    }

    private static boolean isShadowAssassin(LivingEntity entity) {
        return entity instanceof Player player && StarMobNames.isShadowAssassin(player.getGameProfile().name())
            || entity.hasCustomName() && StarMobNames.isShadowAssassin(entity.getCustomName().getString());
    }

    private static StarMobNames.Kind directKind(LivingEntity entity) {
        if (entity instanceof Player player)
            return StarMobNames.isShadowAssassin(player.getGameProfile().name()) ? StarMobNames.Kind.MINI : null;
        return StarMobNames.classify(entity.getCustomName());
    }

    private static boolean isBody(Minecraft client, LivingEntity body) {
        return !(body instanceof ArmorStand) && body.isAlive() && !body.isRemoved()
            && body != client.player
            && (!(body instanceof Player player) || StarMobNames.isShadowAssassin(player.getGameProfile().name())
                || (client.getConnection() != null
                && client.getConnection().getPlayerInfo(player.getUUID()) == null));
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!canRender(client) || client.level != level || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        StarMobConfig config = StarMobConfig.get();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean filled = "Filled".equals(config.style) || "Both".equals(config.style);
        boolean outline = !"Filled".equals(config.style);
        List<Box> frame = new ArrayList<>(targets.size());
        for (Target target : targets) {
            LivingEntity entity = target.entity;
            if (!isBody(client, entity) || (config.hideInvisible && entity.isInvisible() && !target.shadowAssassin)) continue;
            if (target.tag != null && target.tag.isRemoved()) continue;
            if (!StarMobScope.visible(room, client.player.position(), entity.position(), config.range)) continue;
            AABB box = StarMobLayout.box(entity.getBoundingBox(), entity.position(), entity.getPosition(partialTick), camera.pos);
            if (box == null || box.contains(0, 0, 0)) continue;
            int rgb = config.color(target.kind) & 0xFFFFFF;
            frame.add(new Box(box, rgb, filled ? StarMobVisuals.fillColor(rgb, config.fillOpacity, box.getCenter().lengthSqr()) : 0));
        }
        if (frame.isEmpty()) return;
        if (filled) frame.sort(Comparator.comparingDouble((Box box) -> box.bounds.getCenter().lengthSqr()).reversed());
        var snapshot = List.copyOf(frame);
        var pose = context.poseStack();
        if (filled && config.fillOpacity > 0) context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.FILLED,
            (matrix, vertices) -> {
                for (Box box : snapshot) StarMobBoxes.fillVisible(matrix, vertices, box.bounds, box.fillColor);
            });
        if (!outline) return;
        float lineWidth = Math.clamp(config.lineWidth, 1, 6);
        boolean contrast = config.outlineContrast;
        context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.OUTLINE, (matrix, vertices) -> {
            if (contrast) for (Box box : snapshot)
                StarMobBoxes.outline(matrix, vertices, box.bounds, 0xFF000000, lineWidth + 2);
            for (Box box : snapshot)
                StarMobBoxes.outline(matrix, vertices, box.bounds, 0xFF000000 | box.rgb, lineWidth);
        });
    }
}
