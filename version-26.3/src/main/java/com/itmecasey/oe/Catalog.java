package com.itmecasey.oe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/** What the mod has to register, from a file in the jar: it is needed before there are data packs. */
public final class Catalog {
    public record Loot(String rarity, int stack) {
    }

    /** Where a piece stands on the shelf, how large, and the point of its model that touches the board. All in blocks. */
    public record Spot(Vec3 foot, float scale, Vec3 low) {
    }

    /** From the smallest piece of money to the largest, with how many are in a stack. */
    public static final Map<String, Integer> MONEY = new LinkedHashMap<>();
    public static final Map<String, Loot> LOOT = new LinkedHashMap<>();
    public static final Map<String, Spot> SHELF = new LinkedHashMap<>();
    public static final List<String> CHESTS = new ArrayList<>();

    static {
        try (Reader reader = new InputStreamReader(Catalog.class.getResourceAsStream("/data/oe/oe_items.json"), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(reader).getAsJsonObject();
            all.getAsJsonObject("money").asMap().forEach((id, money) -> MONEY.put(id, money.getAsJsonObject().get("stack").getAsInt()));
            all.getAsJsonObject("loot").asMap().forEach((id, loot) -> LOOT.put(id, new Loot(loot.getAsJsonObject().get("rarity").getAsString(), loot.getAsJsonObject().get("stack").getAsInt())));
            all.getAsJsonObject("shelf").asMap().forEach((id, spot) -> SHELF.put(id,
                new Spot(vec(spot.getAsJsonObject().get("foot")), spot.getAsJsonObject().get("scale").getAsFloat(), vec(spot.getAsJsonObject().get("low")))));
            all.getAsJsonArray("chests").forEach(chest -> CHESTS.add(chest.getAsString()));
        } catch (IOException e) {
            throw new IllegalStateException("oe_items.json cannot be read", e);
        }
    }

    private Catalog() {
    }

    private static Vec3 vec(JsonElement e) {
        return new Vec3(e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble(), e.getAsJsonArray().get(2).getAsDouble());
    }
}
