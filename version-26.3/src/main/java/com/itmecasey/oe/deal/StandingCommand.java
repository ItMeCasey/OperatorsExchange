package com.itmecasey.oe.deal;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** {@code /oe standing add <players> <trader> <amount>}, for quest rewards and map makers. */
public final class StandingCommand {
    private StandingCommand() {
    }

    public static void init() {
        BarelyCoreEvents.commands((dispatcher, context) -> dispatcher.register(Commands.literal(ModInfo.ID).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("standing").then(Commands.literal("add").then(Commands.argument("players", EntityArgument.players())
                .then(Commands.argument("trader", IdentifierArgument.id())
                    .suggests((c, builder) -> SharedSuggestionProvider.suggestResource(MarketLoader.get(c.getSource().getServer()).traders().stream().map(Market.Trader::id), builder))
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(c -> {
                        MinecraftServer server = c.getSource().getServer();
                        Identifier trader = IdentifierArgument.getId(c, "trader");
                        if (MarketLoader.get(server).trader(trader) == null) {
                            c.getSource().sendFailure(Component.translatable("command.oe.no_trader", trader.toString()));
                            return 0;
                        }
                        int amount = IntegerArgumentType.getInteger(c, "amount");
                        var players = EntityArgument.getPlayers(c, "players");
                        for (ServerPlayer player : players) {
                            Ledgers.of(server).account(player.getUUID(), trader).earn(amount);
                        }
                        Ledgers.of(server).setDirty();
                        c.getSource().sendSuccess(() -> Component.translatable("command.oe.standing", amount, Component.translatable("trader." + trader.getNamespace() + "." + trader.getPath()), players.size()), true);
                        return players.size();
                    }))))))));
    }
}
