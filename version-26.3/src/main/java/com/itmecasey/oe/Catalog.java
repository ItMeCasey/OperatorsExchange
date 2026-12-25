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
import org.jspecify.annotations.Nullable;

/** What the mod has to register, from a file in the jar: it is needed before there are data packs. */
public final class Catalog {
    public record Loot(String rarity, int stack) {
    }

    /** Where a piece stands on the shelf, how large, and the point of its model that touches the board. All in blocks. */
    public record Spot(Vec3 foot, float scale, Vec3 low) {
    }

    /** What can be searched: how many slots it has, how many things that fit the place are in it, how likely money is, and how it sounds. Furniture has no shape. */
    public record Find(int slots, int leastFromPlace, int mostFromPlace, float money, String sound, double @Nullable [] shape) {
    }

    /** How a thing lies in the world: turned around its middle, scaled, then moved, so that it rests on the spot. In blocks and degrees. */
    public record Rest(float scale, Vec3 rotation, Vec3 offset, Vec3 size) {
    }

    /** From the smallest piece of money to the largest, with how many are in a stack. */
    public static final Map<String, Integer> MONEY = new LinkedHashMap<>();
    public static final Map<String, Loot> LOOT = new LinkedHashMap<>();
    public static final Map<String, Spot> SHELF = new LinkedHashMap<>();
    public static final List<String> CHESTS = new ArrayList<>();
    public static final Map<String, Find> FINDS = new LinkedHashMap<>();
    public static final Map<String, Rest> RESTS = new LinkedHashMap<>();
    public static final List<String> PLACES = new ArrayList<>();

    static {
        try (Reader reader = new InputStreamReader(Catalog.class.getResourceAsStream("/data/oe/oe_items.json"), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(reader).getAsJsonObject();
            all.getAsJsonObject("money").asMap().forEach((id, money) -> MONEY.put(id, money.getAsJsonObject().get("stack").getAsInt()));
            all.getAsJsonObject("loot").asMap().forEach((id, loot) -> LOOT.put(id, new Loot(loot.getAsJsonObject().get("rarity").getAsString(), loot.getAsJsonObject().get("stack").getAsInt())));
            all.getAsJsonObject("shelf").asMap().forEach((id, spot) -> SHELF.put(id,
                new Spot(vec(spot.getAsJsonObject().get("foot")), spot.getAsJsonObject().get("scale").getAsFloat(), vec(spot.getAsJsonObject().get("low")))));
            all.getAsJsonArray("chests").forEach(chest -> CHESTS.add(chest.getAsString()));
            all.getAsJsonArray("places").forEach(place -> PLACES.add(place.getAsString()));
            all.getAsJsonObject("finds").asMap().forEach((id, e) -> {
                JsonObject find = e.getAsJsonObject();
                double[] shape = find.has("shape") ? find.getAsJsonArray("shape").asList().stream().mapToDouble(JsonElement::getAsDouble).toArray() : null;
                FINDS.put(id, new Find(find.get("slots").getAsInt(), find.getAsJsonArray("place").get(0).getAsInt(), find.getAsJsonArray("place").get(1).getAsInt(), find.get("money").getAsFloat(), find.get("sound").getAsString(), shape));
            });
            all.getAsJsonObject("rests").asMap().forEach((id, e) -> {
                JsonObject rest = e.getAsJsonObject();
                RESTS.put(id, new Rest(rest.get("scale").getAsFloat(), vec(rest.get("rotation")), vec(rest.get("offset")), vec(rest.get("size"))));
            });
        } catch (IOException e) {
            throw new IllegalStateException("oe_items.json cannot be read", e);
        }
    }

    private Catalog() {
    }

    /** The searchable things that are blocks of this mod. */
    public static List<String> findBlocks() {
        return FINDS.entrySet().stream().filter(find -> find.getValue().shape != null).map(Map.Entry::getKey).toList();
    }

    private static Vec3 vec(JsonElement e) {
        return new Vec3(e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble(), e.getAsJsonArray().get(2).getAsDouble());
    }
}
