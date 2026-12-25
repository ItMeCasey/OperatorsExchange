package com.itmecasey.oe;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.util.List;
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

    public static Supplier<Double> sellFactor = () -> 1.0;
    public static Supplier<Double> buyFactor = () -> 1.0;
    public static Supplier<Double> priceFallFactor = () -> 1.0;
    public static Supplier<Double> priceRecoveryFactor = () -> 1.0;
    public static Supplier<Double> stockFactor = () -> 1.0;
    public static Supplier<Boolean> swaps = () -> true;
    public static Supplier<Double> levelStandingFactor = () -> 1.0;
    public static Supplier<Boolean> levelsNeedTasks = () -> true;
    public static Supplier<Double> tradeStandingFactor = () -> 1.0;
    public static Supplier<Boolean> tasks = () -> true;
    public static Supplier<Integer> dailyTasks = () -> 2;
    public static Supplier<Integer> weeklyTasks = () -> 1;
    public static Supplier<Boolean> repeatTasks = () -> true;
    public static Supplier<Double> repeatWaitFactor = () -> 1.0;
    public static Supplier<Double> goalCountFactor = () -> 1.0;
    public static Supplier<Boolean> nightGoals = () -> true;
    public static Supplier<Boolean> foundInRaidGoals = () -> true;
    public static Supplier<Double> rewardScripFactor = () -> 1.0;
    public static Supplier<Double> rewardStandingFactor = () -> 1.0;
    public static Supplier<Double> rewardXpFactor = () -> 1.0;
    public static Supplier<Double> rewardSkillXpFactor = () -> 1.0;
    public static Supplier<Double> rewardItemFactor = () -> 1.0;
    public static Supplier<Boolean> insurance = () -> true;
    public static Supplier<Double> insurancePriceFactor = () -> 1.0;
    public static Supplier<Double> lootFactor = () -> 1.0;
    public static Supplier<Double> moneyChanceFactor = () -> 1.0;
    public static Supplier<Double> looseLootFactor = () -> 1.0;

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
        b.push("market");
        sellFactor = b.define("sellFactor", 1.0, 0.0, 100.0);
        buyFactor = b.define("buyFactor", 1.0, 0.01, 100.0);
        priceFallFactor = b.define("priceFallFactor", 1.0, 0.0, 10.0);
        priceRecoveryFactor = b.define("priceRecoveryFactor", 1.0, 0.0, 100.0);
        stockFactor = b.define("stockFactor", 1.0, 0.1, 100.0);
        swaps = b.define("swaps", true);
        b.pop();
        b.push("levels");
        levelStandingFactor = b.define("levelStandingFactor", 1.0, 0.0, 100.0);
        levelsNeedTasks = b.define("levelsNeedTasks", true);
        tradeStandingFactor = b.define("tradeStandingFactor", 1.0, 0.0, 100.0);
        b.pop();
        b.push("tasks");
        tasks = b.define("tasks", true);
        dailyTasks = b.define("dailyTasks", 2, 0, 10);
        weeklyTasks = b.define("weeklyTasks", 1, 0, 10);
        repeatTasks = b.define("repeatTasks", true);
        repeatWaitFactor = b.define("repeatWaitFactor", 1.0, 0.01, 100.0);
        goalCountFactor = b.define("goalCountFactor", 1.0, 0.1, 10.0);
        nightGoals = b.define("nightGoals", true);
        foundInRaidGoals = b.define("foundInRaidGoals", true);
        b.pop();
        b.push("rewards");
        rewardScripFactor = b.define("rewardScripFactor", 1.0, 0.0, 100.0);
        rewardStandingFactor = b.define("rewardStandingFactor", 1.0, 0.0, 100.0);
        rewardXpFactor = b.define("rewardXpFactor", 1.0, 0.0, 100.0);
        rewardSkillXpFactor = b.define("rewardSkillXpFactor", 1.0, 0.0, 100.0);
        rewardItemFactor = b.define("rewardItemFactor", 1.0, 0.0, 10.0);
        b.pop();
        b.push("insurance");
        insurance = b.define("insurance", true);
        insurancePriceFactor = b.define("insurancePriceFactor", 1.0, 0.0, 100.0);
        b.pop();
        b.push("loot");
        lootFactor = b.define("lootFactor", 1.0, 0.0, 5.0);
        moneyChanceFactor = b.define("moneyChanceFactor", 1.0, 0.0, 10.0);
        looseLootFactor = b.define("looseLootFactor", 1.0, 0.0, 1.0);
        b.pop();
        b.register();
    }

    /** A number as a config multiplier leaves it: nothing only when the multiplier or the number is. */
    public static int scaled(int number, double factor) {
        return number <= 0 || factor <= 0 ? 0 : (int) Math.clamp(Math.round(number * factor), 1, 1_000_000_000);
    }

    /** What a level takes, from what the data says. */
    public static List<Integer> levels(List<Integer> written) {
        return written.stream().map(standing -> (int) Math.min(1_000_000_000, Math.round(standing * levelStandingFactor.get()))).toList();
    }

    /** What traders pay for things. */
    public static double sellPrices() {
        return priceFactor.get() * sellFactor.get();
    }

    /** What traders ask. */
    public static double buyPrices() {
        return priceFactor.get() * buyFactor.get();
    }

    /** Theater has no hideout yet, so automatic is on. In a raid nobody trades either way, see {@link com.itmecasey.oe.deal.Zones}. */
    public static boolean radioWorks() {
        return radio.get() != Radio.OFF;
    }
}
