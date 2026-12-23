package com.peter.slate.core.bootstrap;

import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.core.ui.screens.MultiChatMacrosScreen;
import com.peter.slate.core.ui.screens.SlateHudScreen;
import com.peter.slate.core.ui.settings.SlateConfigScreen;

import com.peter.slate.dungeons.fastleap.FastLeapConfig;
import com.peter.slate.dungeons.fastleap.FastLeapManager;
import com.peter.slate.dungeons.fastleap.PartyRoleTracker;
import com.peter.slate.dungeons.highlight.DungeonHighlights;
import com.peter.slate.dungeons.highlight.RoomHighlights;
import com.peter.slate.dungeons.invincibility.InvincibilityTimers;
import com.peter.slate.dungeons.m4macro.M4MacroClient;
import com.peter.slate.dungeons.relic.RelicPickup;
import com.peter.slate.dungeons.relic.RelicTimer;
import com.peter.slate.dungeons.secrettimers.SecretTimers;
import com.peter.slate.dungeons.starmob.StarMobEsp;
import com.peter.slate.dungeons.warpcooldown.WarpCooldown;
import com.peter.slate.f7.autoss.AutoSSMod;
import com.peter.slate.f7.dragons.DragonHealth;
import com.peter.slate.f7.dragons.DragonTimers;
import com.peter.slate.f7.lightshelper.LightsHelper;
import com.peter.slate.f7.storm.StormAlerts;
import com.peter.slate.f7.storm.StormTimer;
import com.peter.slate.f7.terminaltimes.TerminalTimes;
import com.peter.slate.f7.termreminder.TermReminder;
import com.peter.slate.general.autoclicker.AutoclickerClient;
import com.peter.slate.general.blockbreaksound.BlockBreakSoundClient;
import com.peter.slate.general.commandkeybind.CommandKeybind;
import com.peter.slate.general.freelook.Freelook;
import com.peter.slate.general.hidetooltip.HideTooltipMod;
import com.peter.slate.general.notifications.ToggleNotifications;
import com.peter.slate.general.partykick.KickListManager;
import com.peter.slate.general.partykick.PartyJoinKicker;
import com.peter.slate.general.partykick.SlCommand;
import com.peter.slate.general.slotlocking.SlotLocking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/** Registers modules, client commands and configuration screens. */
public class SlateClient implements ClientModInitializer {

    public static final String MOD_ID = "slate";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Open screens on the next tick, after chat has finished closing.
    private static final AtomicBoolean OPEN_REQUESTED = new AtomicBoolean(false);
    private static final AtomicBoolean HUD_OPEN_REQUESTED = new AtomicBoolean(false);
    private static final AtomicBoolean MACROS_OPEN_REQUESTED = new AtomicBoolean(false);

    private static FastLeapConfig fastLeapConfig;
    private static PartyRoleTracker partyRoleTracker;
    private static FastLeapManager fastLeapManager;
    private static int fastLeapTickCounter = 0;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[slate] Initializing merged mod...");
        ToggleNotifications.register();
        com.peter.slate.general.chatalerts.CustomChatAlerts.register();

        new M4MacroClient().onInitializeClient();
        new HideTooltipMod().onInitializeClient();
        new AutoSSMod().onInitializeClient();
        new AutoclickerClient().onInitializeClient();
        CommandKeybind.register();
        SlotLocking.register();
        BlockBreakSoundClient.register();

        KickListManager.load();
        SlCommand.register();
        PartyJoinKicker.register();
        TerminalTimes.register();
        LightsHelper.register();
        TermReminder.register();
        StormAlerts.register();
        StormTimer.register();
        Freelook.register();
        com.peter.slate.general.fullbright.Fullbright.register();
        com.peter.slate.general.ragtimer.RagTimer.register();
        InvincibilityTimers.register();
        RelicPickup.register();
        RelicTimer.register();
        DragonTimers.register();
        DragonHealth.register();
        SecretTimers.register();
        WarpCooldown.register();
        StarMobEsp.register();
        RoomHighlights.register();
        DungeonHighlights.register();
        com.peter.slate.slayer.shuriken.ShurikenAlert.register();
        com.peter.slate.slayer.sven.SvenHelper.register();
        com.peter.slate.slayer.miniboss.SlayerMinibossEsp.register();
        com.peter.slate.slayer.bossesp.SlayerBossEsp.register();
        com.peter.slate.slayer.bossspawn.SlayerBossSpawned.register();

        fastLeapConfig = FastLeapConfig.load();
        partyRoleTracker = new PartyRoleTracker(fastLeapConfig);
        fastLeapManager = new FastLeapManager(fastLeapConfig, partyRoleTracker);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (fastLeapTickCounter++ % 20 == 0) { // ~once/sec
                partyRoleTracker.refreshState(client);
            }
        });

        registerCommand();
        registerScreenOpener();

        LOGGER.info("[slate] All features initialized.");
    }

    public static FastLeapConfig getFastLeapConfig() {
        return fastLeapConfig;
    }

    public static void handleFastLeapChat(String message) {
        Minecraft client = Minecraft.getInstance();
        if (partyRoleTracker == null || !client.isSameThread()) return;
        partyRoleTracker.onGameMessage(message);
    }

    public static FastLeapManager getFastLeapManager() {
        return fastLeapManager;
    }

    public static boolean isInDungeon() {
        return partyRoleTracker != null && partyRoleTracker.isInDungeon();
    }

    public static boolean isInDungeon(Minecraft client) {
        return partyRoleTracker != null && partyRoleTracker.isInDungeon(client);
    }

    public static boolean isMasterSeven(Minecraft client) {
        return partyRoleTracker != null && partyRoleTracker.isMasterSeven(client);
    }

    public static boolean isInDragonsPhase() {
        return partyRoleTracker != null && "P5".equals(partyRoleTracker.getCurrentPhase());
    }

    public static boolean isBossStarted() {
        return partyRoleTracker != null && partyRoleTracker.isBossStarted();
    }

    private void registerCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            var root = dispatcher.register(ClientCommands.literal("slate")
                .executes(ctx -> {
                    OPEN_REQUESTED.set(true);
                    return 1;
                })
                .then(ClientCommands.literal("hud").executes(ctx -> {
                    HUD_OPEN_REQUESTED.set(true);
                    return 1;
                }))
                .then(ClientCommands.literal("macros").executes(ctx -> {
                    MACROS_OPEN_REQUESTED.set(true);
                    return 1;
                }))
            );
            dispatcher.register(ClientCommands.literal("pu").executes(root.getCommand()).redirect(root));
            dispatcher.register(ClientCommands.literal("pa").executes(root.getCommand()).redirect(root));
        });
    }

    private void registerScreenOpener() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (MACROS_OPEN_REQUESTED.compareAndSet(true, false)) {
                MinecraftGuiAccess.setScreen(client, new MultiChatMacrosScreen());
                return;
            }
            if (HUD_OPEN_REQUESTED.compareAndSet(true, false)) {
                MinecraftGuiAccess.setScreen(client, new SlateHudScreen());
                return;
            }
            if (OPEN_REQUESTED.compareAndSet(true, false)) {
                try {
                    LOGGER.info("[slate] Opening config screen now. Current screen before open: {}",
                        MinecraftGuiAccess.screen(client) == null ? "null" : MinecraftGuiAccess.screen(client).getClass().getName());
                    MinecraftGuiAccess.setScreen(client, SlateConfigScreen.create(null));
                    LOGGER.info("[slate] setScreen call completed. Current screen after open: {}",
                        MinecraftGuiAccess.screen(client) == null ? "null" : MinecraftGuiAccess.screen(client).getClass().getName());
                } catch (Throwable t) {
                    LOGGER.error("[slate] Exception while opening config screen!", t);
                }
            }
        });
    }
}
