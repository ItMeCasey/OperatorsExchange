package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.ModInfo;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.OperatorsExchange;
import com.itmecasey.oe.find.Searches;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** The client half of {@link OperatorsExchange}. */
public final class OeClient {
    private OeClient() {
    }

    public static void init() {
        OperatorsExchange.onTrade = TradeScreen::show;
        BarelyCoreClient.blockEntityRenderer(OeContent::shelfType, context -> new ShelfRenderer());
        BarelyCoreClient.entityRenderer(() -> OeContent.FIND, FindRenderer::new);
        BarelyCoreClient.entityRenderer(() -> OeContent.SEARCHED, NoopRenderer::new);
        BarelyCoreClient.screen(Searches.SEARCH::type, SearchScreen::new);
        BarelyCoreClient.screen(Searches.SETUP::type, SetupScreen::new);
        BarelyCoreClient.configScreen(ModInfo.ID);
        if (BarelyCoreMods.isLoaded("oa")) {
            WeaponUse.init();
            if (BarelyCoreMods.isLoaded("ot")) {
                InsuranceContextMenu.init();
            }
        }
    }
}
