package com.peter.slate.mixin.f7.storm;

import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.f7.storm.StormEnrageWarning;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = MinecraftGuiAccess.HUD_CLASS)
public abstract class StormHudMixin {
    @Inject(method = {"setTitle", "setSubtitle"}, at = @At("HEAD"), cancellable = true)
    private void slate$hideStormWarningTitle(Component text, CallbackInfo ci) {
        if (text != null && StormEnrageWarning.matches(text.getString())) ci.cancel();
    }

    @Inject(method = "setOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void slate$hideStormWarningOverlay(Component text, boolean animateColor, CallbackInfo ci) {
        if (text != null && StormEnrageWarning.matches(text.getString())) ci.cancel();
    }
}
