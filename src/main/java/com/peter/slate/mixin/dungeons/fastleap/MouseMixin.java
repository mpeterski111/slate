package com.peter.slate.mixin.dungeons.fastleap;

import com.peter.slate.core.compat.MinecraftGuiAccess;
import com.peter.slate.core.bootstrap.SlateClient; // adjust if FastLeapManager is stored elsewhere
import com.peter.slate.core.compat.MinecraftVersionCompat;
import com.peter.slate.general.slotlocking.SlotLocking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonInfo; // new 26.1 record: (int button, int modifiers) — the button annotation is just a marker, still a plain GLFW int
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tracks mouse bindings and dispatches slot-locking and FastLeap clicks. */
@Mixin(MouseHandler.class)
public class MouseMixin {

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void slate$onButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        boolean pressed = action == InputConstants.PRESS;
        MinecraftVersionCompat.trackMouseButton(info.button(), pressed);
        com.peter.slate.general.commandkeybind.CommandKeybind.onMouseButton(client,
            MinecraftVersionCompat.portableMouseButton(info.button()), pressed);
        if (pressed && MinecraftGuiAccess.screen(client) instanceof AbstractContainerScreen<?> screen
            && SlotLocking.mousePressed(screen, info)) {
            ci.cancel();
            return;
        }
        if (MinecraftVersionCompat.portableMouseButton(info.button()) != 0 || !pressed) {
            if (com.peter.slate.general.autoclicker.AutoclickerClient.interceptMouseButton(client, info.button(), pressed)) ci.cancel();
            return;
        }

        if (client.player == null || MinecraftGuiAccess.screen(client) != null || SlateClient.getFastLeapConfig() == null) return;

        ItemStack held = client.player.getMainHandItem();
        boolean holdingSpiritLeap = com.peter.slate.dungeons.fastleap.FastLeapConfig.SPIRIT_LEAP_ITEM_NAMES.stream()
            .anyMatch(match -> held.getHoverName().getString().contains(match));

        if (!holdingSpiritLeap) {
            if (com.peter.slate.general.autoclicker.AutoclickerClient.interceptMouseButton(client, info.button(), pressed)) ci.cancel();
            return;
        }

        boolean handled = SlateClient.getFastLeapManager().tryFastLeap(client);
        if (handled) {
            ci.cancel();
        } else if (com.peter.slate.general.autoclicker.AutoclickerClient.interceptMouseButton(client, info.button(), pressed)) ci.cancel();
    }
}
