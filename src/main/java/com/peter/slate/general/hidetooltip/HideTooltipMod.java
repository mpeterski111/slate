package com.peter.slate.general.hidetooltip;

import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.general.input.ToggleKey;
import com.peter.slate.general.notifications.ToggleNotifications;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * GUI-driven, same pattern as AutoClick: toggle key is bound through
 * SlateConfigScreen (raw GLFW code in HideTooltipConfig.toggleKeyCode),
 * polled manually each tick rather than a registered Fabric KeyMapping.
 */
@Environment(EnvType.CLIENT)
public class HideTooltipMod implements ClientModInitializer {

    private final ToggleKey toggleKey = new ToggleKey();

    @Override
    public void onInitializeClient() {
        HideTooltipConfig.get(); // make sure config is loaded at startup

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            HideTooltipConfig cfg = HideTooltipConfig.get();

            boolean keyDown = cfg.toggleKeyCode != -1
                    && com.peter.slate.core.compat.MinecraftVersionCompat.isKeyDown(client, cfg.toggleKeyCode);
            if (toggleKey.update(keyDown, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                cfg.tooltipHidden = !cfg.tooltipHidden;
                cfg.save();
                if (client.player != null) {
                    ToggleNotifications.toggle("Hide Tooltip", cfg.tooltipHidden);
                }
            }
        });
    }
}
