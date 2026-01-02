package me.deadlymc.damagetint.mixin;

import com.mojang.brigadier.StringReader;
import me.deadlymc.damagetint.commands.ClientCommandManager;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
    private void onSendMessage(String chatText, boolean addToHistory, CallbackInfo ci) {
        if (!chatText.startsWith("/")) return;

        StringReader reader = new StringReader(chatText);
        reader.skip(); // пропускаем '/'

        int cursor = reader.getCursor();
        String commandName = reader.canRead() ? reader.readUnquotedString() : "";
        reader.setCursor(cursor);

        if ("tint".equals(commandName)) {
            ClientCommandManager.executeCommand(reader, chatText);
            ci.cancel();
        }
    }
}
