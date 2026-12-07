package dev.cybernetics2077.city;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Personal queries are public; targeted queries and account edits require an operator. */
public final class StreetCredCommands {
  static LiteralArgumentBuilder<CommandSourceStack> tree() {
    return Commands.literal("streetcred")
        .executes(c -> query(c.getSource(), c.getSource().getPlayerOrException()))
        .then(
            Commands.literal("get")
                .executes(c -> query(c.getSource(), c.getSource().getPlayerOrException()))
                .then(
                    Commands.argument("player", EntityArgument.player())
                        .requires(s -> s.hasPermission(2))
                        .executes(
                            c -> query(c.getSource(), EntityArgument.getPlayer(c, "player")))))
        .then(
            Commands.literal("set")
                .requires(s -> s.hasPermission(2))
                .then(
                    Commands.argument("player", EntityArgument.player())
                        .then(
                            Commands.argument(
                                    "amount",
                                    IntegerArgumentType.integer(0, StreetAccount.MAX_STREET_CRED))
                                .executes(
                                    c ->
                                        change(
                                            c.getSource(),
                                            EntityArgument.getPlayer(c, "player"),
                                            IntegerArgumentType.getInteger(c, "amount"),
                                            false)))))
        .then(
            Commands.literal("add")
                .requires(s -> s.hasPermission(2))
                .then(
                    Commands.argument("player", EntityArgument.player())
                        .then(
                            Commands.argument("amount", IntegerArgumentType.integer())
                                .executes(
                                    c ->
                                        change(
                                            c.getSource(),
                                            EntityArgument.getPlayer(c, "player"),
                                            IntegerArgumentType.getInteger(c, "amount"),
                                            true)))));
  }

  private static int query(CommandSourceStack source, ServerPlayer player) {
    int value = player.getData(CityContent.ACCOUNT).streetCred();
    source.sendSuccess(
        () ->
            Component.translatable(
                "cybernetics2077.command.streetcred.query", player.getDisplayName(), value),
        false);
    return value;
  }

  private static int change(
      CommandSourceStack source, ServerPlayer player, int amount, boolean add) {
    var account = player.getData(CityContent.ACCOUNT);
    int value =
        add
            ? (int)
                Math.clamp((long) account.streetCred() + amount, 0, StreetAccount.MAX_STREET_CRED)
            : amount;
    account.setStreetCred(value);
    player.containerMenu.broadcastChanges();
    source.sendSuccess(
        () ->
            Component.translatable(
                "cybernetics2077.command.streetcred.changed", player.getDisplayName(), value),
        true);
    return 1;
  }

  private StreetCredCommands() {}
}
