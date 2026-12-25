package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.market.Lenient;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Which tasks each player has done, and how far they are with those that are counted as they happen. */
public final class TaskProgress extends SavedData {
    private record Entry(UUID player, List<String> done, Map<String, Integer> counts, Map<String, Long> at) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("player").forGetter(Entry::player), Codec.STRING.listOf().fieldOf("done").forGetter(Entry::done),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("counts").forGetter(Entry::counts),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("at", Map.of()).forGetter(Entry::at)).apply(i, Entry::new));
    }

    private static final Codec<TaskProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
        Lenient.list(Entry.CODEC).fieldOf("players").forGetter(TaskProgress::entries)).apply(i, TaskProgress::new));
    public static final SavedDataType<TaskProgress> TYPE = new SavedDataType<>(Ids.id("tasks"), TaskProgress::new, CODEC);

    private final Map<UUID, Set<String>> done = new HashMap<>();
    private final Map<UUID, Map<String, Integer>> counts = new HashMap<>();

    /** When each was last done, for those that come again. */
    private final Map<UUID, Map<String, Long>> at = new HashMap<>();

    private TaskProgress() {
    }

    private TaskProgress(List<Entry> entries) {
        entries.forEach(entry -> {
            done.put(entry.player, new HashSet<>(entry.done));
            counts.put(entry.player, new HashMap<>(entry.counts));
            at.put(entry.player, new HashMap<>(entry.at));
        });
    }

    private List<Entry> entries() {
        Set<UUID> players = new HashSet<>(done.keySet());
        players.addAll(counts.keySet());
        List<Entry> out = new ArrayList<>();
        players.forEach(player -> out.add(new Entry(player, List.copyOf(done.getOrDefault(player, Set.of())), counts.getOrDefault(player, Map.of()), at.getOrDefault(player, Map.of()))));
        return out;
    }

    public static TaskProgress of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean done(UUID player, String task) {
        return done.getOrDefault(player, Set.of()).contains(task);
    }

    public void finish(UUID player, String task) {
        done.computeIfAbsent(player, id -> new HashSet<>()).add(task);
        at.computeIfAbsent(player, id -> new HashMap<>()).put(task, System.currentTimeMillis());
        counts.getOrDefault(player, new HashMap<>()).keySet().removeIf(key -> key.startsWith(task + "#"));
        setDirty();
    }

    /** Whether a task that comes again every so many hours has waited that long. */
    boolean again(UUID player, String task, double hours) {
        return hours > 0 && System.currentTimeMillis() - at.getOrDefault(player, Map.of()).getOrDefault(task, 0L) >= hours * 3_600_000;
    }

    int count(UUID player, String task, int goal) {
        return counts.getOrDefault(player, Map.of()).getOrDefault(task + "#" + goal, 0);
    }

    void add(UUID player, String task, int goal, int most) {
        int now = count(player, task, goal);
        if (now < most) {
            counts.computeIfAbsent(player, id -> new HashMap<>()).put(task + "#" + goal, now + 1);
            setDirty();
        }
    }
}
