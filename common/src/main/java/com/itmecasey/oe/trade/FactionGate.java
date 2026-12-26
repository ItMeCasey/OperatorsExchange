package com.itmecasey.oe.trade;

import org.jspecify.annotations.Nullable;

/** Filters trader goods by player faction. Goods without a faction are visible to everyone; faction goods only to members of that faction. */
public final class FactionGate {
    private FactionGate() {
    }

    public static boolean allows(String required, @Nullable String playerFaction) {
        return required == null || required.isEmpty() || required.equals(playerFaction);
    }
}
