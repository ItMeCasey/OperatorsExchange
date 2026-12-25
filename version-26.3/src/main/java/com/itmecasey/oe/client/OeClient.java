package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.OperatorsExchange;

/** The client half of {@link OperatorsExchange}. */
public final class OeClient {
    private OeClient() {
    }

    public static void init() {
        OperatorsExchange.onTrade = TradeScreen::show;
        BarelyCoreClient.blockEntityRenderer(OeContent::shelfType, context -> new ShelfRenderer());
        BarelyCoreClient.configScreen(ModInfo.ID);
    }
}
