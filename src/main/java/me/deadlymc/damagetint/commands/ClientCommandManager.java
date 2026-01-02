package me.deadlymc.damagetint.commands;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.*;
import net.minecraft.util.Formatting;

public class ClientCommandManager {

    public static void sendError(Text error) {
        sendFeedback(Text.empty().append(error).formatted(Formatting.RED));
    }

    public static void sendFeedback(Text message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.inGameHud == null) return;
        client.inGameHud.getChatHud().addMessage(message);
    }

    // Credits: Earthcomputer (clientcommands)
    public static int executeCommand(StringReader reader, String command) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        MinecraftClient client = MinecraftClient.getInstance();
        if (player == null) return 1;

        try {
            return client.player.networkHandler
                    .getCommandDispatcher()
                    .execute(reader, client.getNetworkHandler().getCommandSource());
        } catch (CommandSyntaxException exception) {
            sendError(Texts.toText(exception.getRawMessage()));

            if (exception.getInput() != null && exception.getCursor() >= 0) {
                int cursor = Math.min(exception.getCursor(), exception.getInput().length());

                MutableText text = Text.empty()
                        .formatted(Formatting.GRAY);
                        //.styled(style -> style.withClickEvent(
                        //));

                if (cursor > 10) {
                    text.append("...");
                }

                text.append(exception.getInput().substring(Math.max(0, cursor - 10), cursor));

                if (cursor < exception.getInput().length()) {
                    text.append(
                            Text.literal(exception.getInput().substring(cursor))
                                    .formatted(Formatting.RED, Formatting.UNDERLINE)
                    );
                }

                text.append(
                        Text.translatable("command.context.here")
                                .formatted(Formatting.RED, Formatting.ITALIC)
                );

                sendError(text);
            }

            return 1;
        } catch (Exception exception) {
            Text details = Text.literal(
                    exception.getMessage() == null ? exception.getClass().getName() : exception.getMessage()
            );

            sendError(
                    Text.translatable("command.failed")
                            .styled(style -> style.withHoverEvent(
                                    new HoverEvent.ShowText(details)
                            ))
            );

            exception.printStackTrace();
            return 1;
        }
    }
}
