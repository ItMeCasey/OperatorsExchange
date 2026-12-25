package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.block.ShelfBlockEntity;
import com.itmecasey.oe.market.Lenient;
import com.itmecasey.oe.trade.Account;
import com.itmecasey.oe.trade.Drift;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What every trader knows about every player, and whose shelf has which pieces. */
public final class Ledgers extends SavedData {
    private static final Codec<Drift> DRIFT = RecordCodecBuilder.create(i -> i.group(Codec.DOUBLE.fieldOf("part").forGetter(Drift::part), Codec.LONG.fieldOf("at").forGetter(Drift::at)).apply(i, Drift::new));
    private static final Codec<Account> ACCOUNT = RecordCodecBuilder.create(i -> i.group(
        Codec.LONG.fieldOf("standing").forGetter(Account::standing),
        Codec.LONG.fieldOf("stock_since").forGetter(Account::stockSince),
        Codec.LONG.optionalFieldOf("kit_at", 0L).forGetter(Account::kitAt),
        Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("taken").forGetter(Account::taken),
        Codec.unboundedMap(Codec.STRING, DRIFT).fieldOf("drifts").forGetter(Account::drifts)).apply(i, Account::new));

    private record Entry(UUID player, Map<Identifier, Account> accounts) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("player").forGetter(Entry::player), Codec.unboundedMap(Identifier.CODEC, ACCOUNT).fieldOf("accounts").forGetter(Entry::accounts)).apply(i, Entry::new));
    }

    private record Shelf(GlobalPos pos, UUID owner, List<String> pieces) {
        static final Codec<Shelf> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Shelf::pos), UUIDUtil.CODEC.fieldOf("owner").forGetter(Shelf::owner), Codec.STRING.listOf().fieldOf("pieces").forGetter(Shelf::pieces)).apply(i, Shelf::new));
    }

    private static final Codec<Ledgers> CODEC = RecordCodecBuilder.create(i -> i.group(
        Lenient.list(Entry.CODEC).fieldOf("players").forGetter(Ledgers::entries), Lenient.list(Shelf.CODEC).optionalFieldOf("shelves", List.of()).forGetter(all -> List.copyOf(all.shelves.values())),
        UUIDUtil.CODEC.listOf().optionalFieldOf("radios", List.of()).forGetter(all -> List.copyOf(all.radios))).apply(i, Ledgers::new));
    public static final SavedDataType<Ledgers> TYPE = new SavedDataType<>(Ids.id("ledgers"), Ledgers::new, CODEC);

    private final Map<UUID, Map<Identifier, Account>> players = new HashMap<>();
    private final Map<GlobalPos, Shelf> shelves = new HashMap<>();
    /** Who has been given a radio in a Raid world. */
    private final Set<UUID> radios = new HashSet<>();

    private Ledgers() {
    }

    private Ledgers(List<Entry> entries, List<Shelf> shelves, List<UUID> radios) {
        this.radios.addAll(radios);
        entries.forEach(entry -> players.put(entry.player, new HashMap<>(entry.accounts)));
        shelves.forEach(shelf -> this.shelves.put(shelf.pos, shelf));
    }

    private List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        players.forEach((player, accounts) -> out.add(new Entry(player, accounts)));
        return out;
    }

    private transient MinecraftServer server;

    public static Ledgers of(MinecraftServer server) {
        Ledgers ledgers = server.getDataStorage().computeIfAbsent(TYPE);
        ledgers.server = server;
        return ledgers;
    }

    MinecraftServer server() {
        return server;
    }

    boolean hasRadio(UUID player) {
        return radios.contains(player);
    }

    void gaveRadio(UUID player) {
        radios.add(player);
        setDirty();
    }

    /** Call {@link #setDirty()} after changing it. */
    public Account account(UUID player, Identifier trader) {
        return players.computeIfAbsent(player, id -> new HashMap<>()).computeIfAbsent(trader, id -> new Account());
    }

    /** Remembers what is on a shelf. One without pieces is forgotten. */
    public void shelf(GlobalPos pos, UUID owner, List<String> pieces) {
        if (pieces.isEmpty()) {
            shelves.remove(pos);
        } else {
            shelves.put(pos, new Shelf(pos, owner, List.copyOf(pieces)));
        }
        setDirty();
    }

    /** How many different pieces of the collection stand on this player's shelves. Commands can take a shelf away without a word, so the ones in loaded chunks are looked at. */
    public int pieces(MinecraftServer server, UUID owner) {
        if (shelves.keySet().removeIf(pos -> gone(server.getLevel(pos.dimension()), pos.pos()))) {
            setDirty();
        }
        Set<String> all = new HashSet<>();
        shelves.values().stream().filter(shelf -> shelf.owner.equals(owner)).forEach(shelf -> all.addAll(shelf.pieces));
        return all.size();
    }

    private static boolean gone(ServerLevel level, BlockPos pos) {
        return level != null && level.isLoaded(pos) && !(level.getBlockEntity(pos) instanceof ShelfBlockEntity);
    }
}
