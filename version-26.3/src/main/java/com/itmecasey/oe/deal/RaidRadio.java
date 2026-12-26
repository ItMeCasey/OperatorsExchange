package com.itmecasey.oe.deal;

import com.itmecasey.oe.RaidRules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Previously gave a player of a Raid world a starter radio once while the Safehouse had no telephone.
 * The Safehouse now has its own radio and wall telephone, so no starter radio is granted on first join
 * in Raid worlds. Survival worlds continue to craft the radio via {@code RadioRecipe}.
 */
public final class RaidRadio {
    private RaidRadio() {
    }

    public static void give(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null || RaidRules.in(server)) {
            return;
        }
        // Survival worlds do not grant a starter radio on join; players craft it.
    }
}
