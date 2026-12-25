package com.itmecasey.oe.deal;

import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.trade.Account;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/** A player's level with a trader: what the standing reaches, and no further than the first level whose task is not done. */
public final class Levels {
    private Levels() {
    }

    static int of(MinecraftServer server, Account account, UUID player, Market.Trader trader, List<Integer> steps) {
        int reached = account.level(steps);
        for (int level = 2; level <= reached; level++) {
            String task = trader.levelNeeds().get(level);
            // a task that is not there locks nothing
            if (OeConfig.tasks.get() && OeConfig.levelsNeedTasks.get() && task != null && trader.tasks().stream().anyMatch(one -> one.id().equals(task) && one.rotation().isEmpty()) && !TaskProgress.of(server).done(player, task)) {
                return level - 1;
            }
        }
        return reached;
    }
}
