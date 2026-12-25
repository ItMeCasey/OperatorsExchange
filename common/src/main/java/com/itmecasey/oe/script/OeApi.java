package com.itmecasey.oe.script;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** What scripts can do, as the global {@code OperatorsExchange}. What one kind of script changed goes when it is loaded again. */
public final class OeApi {
    /** The folders of {@code data/<namespace>/oe/} whose files scripts can add. */
    static final List<String> FOLDERS = List.of("value", "trader", "goods", "swap", "market");

    /** The running game. Reads give nothing while there is no server. */
    public interface Game {
        List<String> traders();

        List<Map<String, Object>> goods(String trader);

        List<Map<String, Object>> swaps(String trader);

        Map<String, Object> value(String item);

        Map<String, Object> account(String player, String trader);

        long money(String player);

        boolean radioWorks();

        /** The traders have to be read again. */
        void changed();
    }

    /** A file as a data pack would have it. */
    public record File(String owner, String folder, String id, String json) {
    }

    /** A good or swap that is not offered. */
    public record Removed(String owner, String trader, String good) {
    }

    private static final List<File> FILES = new CopyOnWriteArrayList<>();
    private static final List<Removed> REMOVED = new CopyOnWriteArrayList<>();
    static volatile Game game;

    private final String owner;

    OeApi(String owner) {
        this.owner = owner;
    }

    public static void attach(Game running) {
        game = running;
    }

    public static List<File> files() {
        return List.copyOf(FILES);
    }

    public static List<Removed> removed() {
        return List.copyOf(REMOVED);
    }

    static void forget(String owner) {
        ScriptEvents.clear(owner);
        if (FILES.removeIf(file -> file.owner().equals(owner)) | REMOVED.removeIf(one -> one.owner().equals(owner))) {
            changed();
        }
    }

    private static void changed() {
        if (game != null) {
            game.changed();
        }
    }

    /** Drops what this kind of script listened to and changed. ModJS does it on every reload; a KubeJS server script calls it first. */
    public void clear() {
        forget(owner);
    }

    public void on(String event, Consumer<ScriptEvents.Event> listener) {
        ScriptEvents.on(owner, event, listener);
    }

    /** Adds or replaces a file of {@code data/<namespace>/oe/<folder>/}, given as its JSON. */
    public void data(String folder, String id, String json) {
        if (!FOLDERS.contains(folder)) {
            throw new IllegalArgumentException("OperatorsExchange: unknown folder " + folder + ", use one of " + FOLDERS);
        }
        JsonObject checked = JsonParser.parseString(json).getAsJsonObject();
        FILES.removeIf(file -> file.folder().equals(folder) && file.id().equals(id));
        FILES.add(new File(owner, folder, id, checked.toString()));
        changed();
    }

    /** What an item is worth to sell, and which traders want it: {@code kind} is household, electronics, valuables, military, collection or gear. */
    public void setValue(String item, String kind, double value, String rarity) {
        JsonObject entry = new JsonObject();
        entry.addProperty("value", value);
        entry.addProperty("rarity", rarity);
        JsonObject items = new JsonObject();
        items.add(item, entry);
        JsonObject file = new JsonObject();
        file.addProperty("kind", kind);
        file.add("items", items);
        data("value", "script:value/" + item.replace(':', '/'), file.toString());
    }

    public void addGood(String trader, String id, String item, int count, int price, int level, int stock) {
        JsonObject good = new JsonObject();
        good.addProperty("id", id);
        good.addProperty("item", item);
        good.addProperty("count", count);
        good.addProperty("price", price);
        good.addProperty("level", level);
        good.addProperty("stock", stock);
        offer("goods", "goods", trader, id, good);
    }

    /** {@code give} is what has to be handed over, item id to how many. */
    public void addSwap(String trader, String id, Map<String, ?> give, String item, int count, int level, int stock) {
        JsonObject needs = new JsonObject();
        give.forEach((what, many) -> needs.addProperty(what, ((Number) many).intValue()));
        JsonObject swap = new JsonObject();
        swap.addProperty("id", id);
        swap.add("give", needs);
        swap.addProperty("item", item);
        swap.addProperty("count", count);
        swap.addProperty("level", level);
        swap.addProperty("stock", stock);
        offer("swap", "swaps", trader, id, swap);
    }

    private void offer(String folder, String list, String trader, String id, JsonObject one) {
        var all = new com.google.gson.JsonArray();
        all.add(one);
        JsonObject file = new JsonObject();
        file.addProperty("trader", trader);
        file.add(list, all);
        REMOVED.removeIf(gone -> gone.trader().equals(trader) && gone.good().equals(id));
        data(folder, "script:" + trader.replace(':', '/') + "/" + id, file.toString());
    }

    /** Takes a good or a swap away from a trader. */
    public void remove(String trader, String id) {
        REMOVED.add(new Removed(owner, trader, id));
        changed();
    }

    public List<String> traders() {
        return game == null ? List.of() : game.traders();
    }

    public List<Map<String, Object>> goods(String trader) {
        return game == null ? List.of() : game.goods(trader);
    }

    public List<Map<String, Object>> swaps(String trader) {
        return game == null ? List.of() : game.swaps(trader);
    }

    public Map<String, Object> value(String item) {
        return game == null ? null : game.value(item);
    }

    /** {@code level} and {@code standing} of a player who is online, or null. */
    public Map<String, Object> account(String player, String trader) {
        return game == null ? null : game.account(player, trader);
    }

    public long money(String player) {
        return game == null ? 0 : game.money(player);
    }

    public boolean radioWorks() {
        return game == null || game.radioWorks();
    }

    /** For tests. */
    static List<File> owned(String owner) {
        List<File> out = new ArrayList<>(FILES);
        out.removeIf(file -> !file.owner().equals(owner));
        return out;
    }
}
