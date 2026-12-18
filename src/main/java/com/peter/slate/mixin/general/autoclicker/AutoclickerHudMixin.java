package com.peter.slate.mixin.general.autoclicker;

import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.general.autoclicker.CpsCounterConfig;
import com.peter.slate.general.autoclicker.CpsHud;
import com.peter.slate.core.ui.screens.SlateHudScreen;
import com.peter.slate.general.notifications.ToggleNotifications;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = MinecraftGuiAccess.HUD_CLASS)
public abstract class AutoclickerHudMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void slate$renderCpsCounter(
        GuiGraphicsExtractor graphics,
        DeltaTracker deltaTracker,
        CallbackInfo ci
    ) {
        ToggleNotifications.render(graphics, minecraft);
        com.peter.slate.f7.storm.StormTimer.render(graphics, minecraft);
        com.peter.slate.f7.storm.StormAlerts.render(graphics, minecraft);
        com.peter.slate.f7.termreminder.TermReminder.render(graphics, minecraft);
        com.peter.slate.dungeons.invincibility.InvincibilityTimers.render(graphics, minecraft);
        com.peter.slate.dungeons.secrettimers.SecretTimers.render(graphics, minecraft);
        com.peter.slate.dungeons.relic.RelicTimer.render(graphics, minecraft);
        com.peter.slate.f7.dragons.DragonTimers.render(graphics, minecraft);
        com.peter.slate.f7.terminaltimes.TerminalTimes.renderSimonSaysTitle(graphics, minecraft);
        com.peter.slate.dungeons.warpcooldown.WarpCooldown.render(graphics, minecraft);
        com.peter.slate.general.chatalerts.CustomChatAlerts.render(graphics, minecraft);
        com.peter.slate.general.ragtimer.RagTimer.render(graphics, minecraft);
        com.peter.slate.slayer.bossspawn.SlayerBossSpawned.render(graphics, minecraft);
        com.peter.slate.slayer.shuriken.ShurikenAlert.render(graphics, minecraft);
        CpsCounterConfig config = CpsCounterConfig.get();
        if (!config.enabled || MinecraftGuiAccess.hudHidden(minecraft)
            || minecraft.player == null || MinecraftGuiAccess.screen(minecraft) instanceof SlateHudScreen) return;

        String text = config.cpsCounterStyle.format(com.peter.slate.general.autoclicker.CpsCounter.current());
        int x = CpsHud.clampX(config.cpsHudX, minecraft.getWindow().getGuiScaledWidth(), CpsHud.scaledWidth(minecraft.font, text));
        int y = CpsHud.clampY(config.cpsHudY, minecraft.getWindow().getGuiScaledHeight(), CpsHud.scaledHeight());
        CpsHud.draw(graphics, minecraft.font, config, text, x, y);
    }
}
