package com.itmecasey.oe;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.util.function.Supplier;

public final class OeConfig {
    public enum Radio {
        AUTO, ON, OFF
    }

    public static Supplier<Radio> radio = () -> Radio.AUTO;
    public static Supplier<Integer> deliveryMinutes = () -> 5;
    public static Supplier<Double> refillHours = () -> 4.0;
    public static Supplier<Double> kitHours = () -> 4.0;
    public static Supplier<Double> priceFactor = () -> 1.0;
    public static Supplier<Boolean> pricesDrift = () -> true;
    public static Supplier<Boolean> worldLoot = () -> true;

    public static Supplier<Double> searchTime = () -> 1.0;

    private OeConfig() {
    }

    static void register() {
        BarelyCoreConfigs.Builder b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, "oe-common.toml");
        radio = b.comment("Whether the Trader Radio can be made and used. AUTO: on, until Operator's Theater has a hideout with a telephone.").define("radio", Radio.AUTO);
        deliveryMinutes = b.comment("Minutes until an order lands beside the radio.").define("deliveryMinutes", 5, 0, 1440);
        refillHours = b.comment("Real hours until a trader has everything in stock again, counted from the first purchase.").define("refillHours", 4.0, 0.0, 720.0);
        kitHours = b.comment("Real hours until a trader gives a player another free kit. 0: no kits.").define("kitHours", 4.0, 0.0, 720.0);
        priceFactor = b.comment("All prices, as a factor.").define("priceFactor", 1.0, 0.01, 100.0);
        pricesDrift = b.comment("Traders pay less for more of the same, for a while.").define("pricesDrift", true);
        worldLoot = b.comment("Loot and money are found in chests and carried by illagers.").define("worldLoot", true);
        searchTime = b.comment("How long it takes to find each thing in a container, as a factor. 0: everything is there at once.").define("searchTime", 1.0, 0.0, 10.0);
        b.register();
    }

    /** Theater has no hideout yet, so automatic is on. In a raid nobody trades either way, see {@link com.itmecasey.oe.deal.Zones}. */
    public static boolean radioWorks() {
        return radio.get() != Radio.OFF;
    }
}
