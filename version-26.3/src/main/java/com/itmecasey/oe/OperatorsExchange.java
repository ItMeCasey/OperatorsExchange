package com.itmecasey.oe;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.loot.BarelyCoreLoot;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.oe.compat.Pages;
import com.itmecasey.oe.deal.ContextInsurePayload;
import com.itmecasey.oe.deal.DealPayload;
import com.itmecasey.oe.deal.InsuranceRatesPayload;
import com.itmecasey.oe.deal.InsurePayload;
import com.itmecasey.oe.deal.Insurance;
import com.itmecasey.oe.deal.Orders;
import com.itmecasey.oe.deal.RaidRadio;
import com.itmecasey.oe.deal.StandingCommand;
import com.itmecasey.oe.deal.TaskPayload;
import com.itmecasey.oe.deal.Tasks;
import com.itmecasey.oe.deal.TheaterSkills;
import com.itmecasey.oe.deal.TradePayload;
import com.itmecasey.oe.deal.Trading;
import com.itmecasey.oe.find.Searches;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.recipe.RadioRecipe;
import com.itmecasey.oe.script.KubeJsBridge;
import com.itmecasey.oe.script.ModJsBridge;
import com.itmecasey.oe.script.ScriptGame;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;

public final class OperatorsExchange {
    /** Set by the client. */
    public static Consumer<TradePayload> onTrade = payload -> {
    };

    private OperatorsExchange() {
    }

    public static void init() {
        Registration.init();
        OeConfig.register();
        for (String chest : Catalog.CHESTS) {
            BarelyCoreLoot.addTable(Identifier.withDefaultNamespace("chests/" + chest), Ids.id("extra/" + chest));
        }
        for (String illager : List.of("pillager", "vindicator", "evoker", "illusioner")) {
            BarelyCoreLoot.addTable(Identifier.withDefaultNamespace("entities/" + illager), Ids.id("drops/illager"));
        }
        Searches.init();
        BarelyCoreEvents.reloadListener(Ids.id("market"), new MarketLoader());
        BarelyCorePayloads.playToClient(TradePayload.TYPE, TradePayload.CODEC, (payload, player) -> onTrade.accept(payload));
        BarelyCorePayloads.playToServer(DealPayload.TYPE, DealPayload.CODEC, (payload, player) -> Trading.answer(player, payload));
        BarelyCoreEvents.serverTick(server -> {
            Orders.tick(server);
            Trading.tick(server);
        });
        BarelyCoreEvents.playerJoin(RadioRecipe::show);
        BarelyCoreEvents.playerJoin(RaidRadio::give);
        TheaterSkills.init();
        StandingCommand.init();
        Tasks.init();
        Insurance.init();
        BarelyCorePayloads.playToServer(InsurePayload.TYPE, InsurePayload.CODEC, (payload, player) -> Trading.insure(player, payload));
        BarelyCorePayloads.playToServer(ContextInsurePayload.TYPE, ContextInsurePayload.CODEC, (payload, player) -> Trading.insureContext(player, payload));
        BarelyCorePayloads.playToClient(InsuranceRatesPayload.TYPE, InsuranceRatesPayload.CODEC, (payload, player) -> InsuranceRatesPayload.receive(payload));
        BarelyCoreEvents.playerJoin(player -> BarelyCorePayloads.sendToPlayer(player, InsuranceRatesPayload.build(player)));
        BarelyCorePayloads.playToServer(TaskPayload.TYPE, TaskPayload.CODEC, (payload, player) -> Trading.handIn(player, payload));
        BarelyCoreEvents.playerLeave(Trading::leave);
        BarelyCoreEvents.serverStopping(server -> Trading.clear());

        // recipe viewers: only the server knows what is traded and found
        BarelyCorePayloads.playToClient(Pages.TYPE, Pages.CODEC, (payload, player) -> Pages.receive(payload.pages()));
        BarelyCoreEvents.datapackSync(player -> {
            BarelyCorePayloads.sendToPlayer(player, Pages.build(player.level().getServer()));
            BarelyCorePayloads.sendToPlayer(player, InsuranceRatesPayload.build(player));
        });
        // scripting, when ModJS or KubeJS is installed
        ModJsBridge.install();
        KubeJsBridge.install(BarelyCoreMods.gameDir());
        BarelyCoreEvents.serverStarted(ScriptGame::start);
        BarelyCoreEvents.serverTick(ScriptGame::tick);
        BarelyCoreEvents.serverStopping(server -> ScriptGame.stop());
    }
}
