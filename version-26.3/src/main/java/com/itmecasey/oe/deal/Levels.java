package com.itmecasey.oe.deal;

import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.trade.Account;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A player's level with a trader: what the standing reaches, and no further than the first level whose task is not done. Tasks are quests of Barely
 * Questing. Without it, and for a quest its book does not have, standing alone counts.
 */
public final class Levels {
    private static final Logger LOG = LogUtils.getLogger();
    private static @Nullable Object api;
    private static @Nullable MethodHandle complete;
    private static @Nullable MethodHandle ready;
    private static @Nullable MethodHandle book;
    private static boolean looked;

    private Levels() {
    }

    static int of(Account account, UUID player, Market.Trader trader, List<Integer> steps) {
        int reached = account.level(steps);
        for (int level = 2; level <= reached; level++) {
            String quest = trader.levelNeeds().get(level);
            if (quest != null && !done(player, quest)) {
                return level - 1;
            }
        }
        return reached;
    }

    private static void look() {
        looked = true;
        if (!BarelyCoreMods.isLoaded("barelyquesting")) {
            return;
        }
        try {
            Class<?> type = Class.forName("com.itmecasey.barelyquesting.core.script.QuestApi");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            complete = lookup.findVirtual(type, "isComplete", MethodType.methodType(boolean.class, String.class, String.class));
            ready = lookup.findVirtual(type, "isReady", MethodType.methodType(boolean.class));
            book = lookup.findVirtual(type, "bookJson", MethodType.methodType(String.class));
            api = Class.forName("com.itmecasey.barelyquesting.core.script.Bridges").getField("API").get(null);
        } catch (ReflectiveOperationException e) {
            LOG.error("This version of Barely Questing cannot say which tasks are done, so trader levels need standing only", e);
        }
    }

    private static boolean done(UUID player, String quest) {
        if (!looked) {
            look();
        }
        if (api == null) {
            return true;
        }
        try {
            if (!(boolean) ready.invoke(api)) {
                return true;
            }
            return (boolean) complete.invoke(api, player.toString(), quest) || !has((String) book.invoke(api), quest);
        } catch (Throwable e) {
            LOG.error("Barely Questing does not say whether {} is done", quest, e);
            return true;
        }
    }

    /** Whether the book has a quest of this id. */
    private static boolean has(String json, String quest) {
        for (var chapter : JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("chapters")) {
            for (var one : chapter.getAsJsonObject().getAsJsonArray("quests")) {
                if (one.getAsJsonObject().get("id").getAsString().equals(quest)) {
                    return true;
                }
            }
        }
        return false;
    }
}
