package me.deadlymc.damagetint.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import me.deadlymc.damagetint.TintConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class TintCommand {

    private static final String[] HEALTH_SUGGESTIONS = {"0", "10", "20"};

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> command = literal("tint")
                .executes(TintCommand::status)
                .then(argument("health", FloatArgumentType.floatArg(0F))
                        .suggests((context, builder) -> CommandSource.suggestMatching(HEALTH_SUGGESTIONS, builder))
                        .executes(context -> changeThreshold(FloatArgumentType.getFloat(context, "health")))
                )
                .then(literal("dynamic")
                        .executes(TintCommand::dynamicStatus)
                        .then(argument("value", BoolArgumentType.bool())
                                .executes(context -> setDynamic(BoolArgumentType.getBool(context, "value")))
                        )
                )
                .then(literal("reset")
                        .executes(TintCommand::reset)
                );

        dispatcher.register(command);
    }

    private static int status(CommandContext<ServerCommandSource> context) {
        boolean isDynamic = TintConfig.instance().isDynamic();
        float predefined = TintConfig.instance().getHealth();
        float currentThreshold = isDynamic ? getPlayerMaxHealthOr(predefined) : predefined;

        ClientCommandManager.sendFeedback(
                Text.literal("Predefined health threshold = ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal(formatHpHearts(predefined)).formatted(Formatting.RED, Formatting.BOLD))
                        .append(Text.literal(".").formatted(Formatting.GRAY))
        );

        if (isDynamic) {
            ClientCommandManager.sendFeedback(
                    Text.literal("Current health threshold = ")
                            .formatted(Formatting.GRAY)
                            .append(Text.literal(formatHpHearts(currentThreshold)).formatted(Formatting.RED, Formatting.BOLD))
                            .append(Text.literal(".").formatted(Formatting.GRAY))
            );
        }

        ClientCommandManager.sendFeedback(
                Text.literal(isDynamic
                                ? "Health threshold is updating dynamically! (Ignoring predefined value)"
                                : "Health threshold is not updating dynamically! (Using predefined value)")
                        .formatted(Formatting.GRAY)
        );

        return 0;
    }

    private static int changeThreshold(float health) {
        TintConfig.instance().update(health, false);

        ClientCommandManager.sendFeedback(
                Text.literal("Gradually tint screen at ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal(formatHpHearts(health)).formatted(Formatting.RED, Formatting.BOLD))
                        .append(Text.literal(".").formatted(Formatting.GRAY))
        );

        return 0;
    }

    private static int dynamicStatus(CommandContext<ServerCommandSource> context) {
        boolean isDynamic = TintConfig.instance().isDynamic();

        ClientCommandManager.sendFeedback(
                Text.literal(isDynamic
                                ? "Health threshold is updating dynamically! (Ignoring predefined value)"
                                : "Health threshold is not updating dynamically! (Using predefined value)")
                        .formatted(Formatting.GRAY)
        );

        return 0;
    }

    private static int setDynamic(boolean dynamic) {
        TintConfig.instance().dynamic(dynamic);

        if (TintConfig.instance().isDynamic()) {
            ClientCommandManager.sendFeedback(
                    Text.literal("Health threshold will update dynamically!")
                            .formatted(Formatting.GRAY)
            );
            return 0;
        }

        float predefined = TintConfig.instance().getHealth();
        ClientCommandManager.sendFeedback(
                Text.literal("Health threshold will not update dynamically! Using predefined health threshold = ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal(formatHpHearts(predefined)).formatted(Formatting.RED, Formatting.BOLD))
                        .append(Text.literal(".").formatted(Formatting.GRAY))
        );

        return 0;
    }

    private static int reset(CommandContext<ServerCommandSource> context) {
        TintConfig.instance().update(20F, true);
        ClientCommandManager.sendFeedback(
                Text.literal("Reset all configs to default.")
                        .formatted(Formatting.GRAY)
        );
        return 0;
    }

    private static float getPlayerMaxHealthOr(float fallback) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return fallback;
        return client.player.getMaxHealth();
    }

    private static String formatHpHearts(float health) {
        float hearts = health / 2F;
        // чтобы не было "10.0 hearts" где не надо
        String hp = (health % 1F == 0F) ? String.valueOf((int) health) : String.valueOf(health);
        String hr = (hearts % 1F == 0F) ? String.valueOf((int) hearts) : String.valueOf(hearts);
        return hp + " hp (" + hr + " hearts)";
    }
}
