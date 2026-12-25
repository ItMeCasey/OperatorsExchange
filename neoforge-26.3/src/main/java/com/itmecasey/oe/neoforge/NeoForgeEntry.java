package com.itmecasey.oe.neoforge;

import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.OperatorsExchange;
import com.itmecasey.oe.client.OeClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        OperatorsExchange.init();
        boolean client = FMLEnvironment.getDist() == Dist.CLIENT;
        if (client) {
            Client.init();
        }
        if (System.getenv("MOD_SELFTEST") != null || System.getenv("OE_SELFTEST") != null) {
            dev("SelfTest");
        }
        if (client && System.getenv("OE_TOUR") != null) {
            dev("Tour");
        }
        if (client && System.getenv("OE_PLAY") != null) {
            dev("Play");
        }
    }

    /** Apart from the entry, so that a dedicated server never loads the client's classes. */
    private static final class Client {
        static void init() {
            OeClient.init();
        }
    }

    /** The self test and the client tour only exist in builds made with -PdevTools. */
    private static void dev(String name) {
        try {
            Class.forName("com.itmecasey.oe.neoforge.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name + " is not in this build (run with -PdevTools)", e);
        }
    }
}
