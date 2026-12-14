package com.peter.slate.mixin.general.chatcopy;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
    @Accessor("trimmedMessages") List<GuiMessage.Line> slate$getTrimmedMessages();
    @Accessor("chatScrollbarPos") int slate$getChatScrollbarPos();
    @Invoker("getScale") double slate$getScale();
    @Invoker("getWidth") int slate$getWidth();
    @Invoker("getLineHeight") int slate$getLineHeight();
}
