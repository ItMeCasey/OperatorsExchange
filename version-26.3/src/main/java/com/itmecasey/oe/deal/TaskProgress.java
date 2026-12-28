package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.market.Lenient;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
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
    /** What is picked for one trader's daily or weekly tasks; {@code since} is the day the period began. */
    private record Picked(long since, List<String> tasks) {
        static final Codec<Picked> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("since").forGetter(Picked::since), Codec.STRING.listOf().fieldOf("tasks").forGetter(Picked::tasks)).apply(i, Picked::new));
    }

    private record Entry(UUID player, List<String> done, Map<String, Integer> counts, Map<String, Long> at, Map<String, Picked> picked, List<String> accepted) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("player").forGetter(Entry::player), Codec.STRING.listOf().fieldOf("done").forGetter(Entry::done),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("counts").forGetter(Entry::counts),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("at", Map.of()).forGetter(Entry::at),
            Codec.unboundedMap(Codec.STRING, Picked.CODEC).optionalFieldOf("picked", Map.of()).forGetter(Entry::picked),
            Codec.STRING.listOf().optionalFieldOf("accepted", List.of()).forGetter(Entry::accepted)).apply(i, Entry::new));
    }

    private static final Codec<TaskProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
        Lenient.list(Entry.CODEC).fieldOf("players").forGetter(TaskProgress::entries)).apply(i, TaskProgress::new));
    public static final SavedDataType<TaskProgress> TYPE = new SavedDataType<>(Ids.id("tasks"), TaskProgress::new, CODEC);

    private final Map<UUID, Set<String>> done = new HashMap<>();
    private final Map<UUID, Set<String>> accepted = new HashMap<>();
    private final Map<UUID, Map<String, Integer>> counts = new HashMap<>();

    /** When each was last done, for those that come again. */
    private final Map<UUID, Map<String, Long>> at = new HashMap<>();

    /** By trader and rotation. */
    private final Map<UUID, Map<String, Picked>> picked = new HashMap<>();

    private TaskProgress() {
    }

    private TaskProgress(List<Entry> entries) {
        entries.forEach(entry -> {
            done.put(entry.player, new HashSet<>(entry.done));
            accepted.put(entry.player, new HashSet<>(entry.accepted));
            counts.put(entry.player, new HashMap<>(entry.counts));
            at.put(entry.player, new HashMap<>(entry.at));
            picked.put(entry.player, new HashMap<>(entry.picked));
        });
    }

    private List<Entry> entries() {
        Set<UUID> players = new HashSet<>(done.keySet());
        players.addAll(accepted.keySet());
        players.addAll(counts.keySet());
        players.addAll(picked.keySet());
        List<Entry> out = new ArrayList<>();
        players.forEach(player -> out.add(new Entry(player, List.copyOf(done.getOrDefault(player, Set.of())), counts.getOrDefault(player, Map.of()), at.getOrDefault(player, Map.of()), picked.getOrDefault(player, Map.of()), List.copyOf(accepted.getOrDefault(player, Set.of())))));
        return out;
    }

    public static TaskProgress of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean done(UUID player, String task) {
        return done.getOrDefault(player, Set.of()).contains(task);
    }

    public boolean accepted(UUID player, String task) {
        return accepted.getOrDefault(player, Set.of()).contains(task);
    }

    public void accept(UUID player, String task) {
        if (accepted.computeIfAbsent(player, id -> new HashSet<>()).add(task)) {
            setDirty();
        }
    }

    public void finish(UUID player, String task) {
        Set<String> acc = accepted.get(player);
        if (acc != null) {
            acc.remove(task);
        }
        done.computeIfAbsent(player, id -> new HashSet<>()).add(task);
        at.computeIfAbsent(player, id -> new HashMap<>()).put(task, System.currentTimeMillis());
        Map<String, Integer> c = counts.get(player);
        if (c != null) {
            c.keySet().removeIf(key -> key.startsWith(task + "#"));
        }
        setDirty();
    }

    /** Whether a task that comes again every so many hours has waited that long. */
    boolean again(UUID player, String task, double hours) {
        return hours > 0 && System.currentTimeMillis() - at.getOrDefault(player, Map.of()).getOrDefault(task, 0L) >= hours * 3_600_000;
    }

    /**
     * The tasks picked for a player out of one trader's daily or weekly pool for the period that began on {@code since}. A new period forgets what was
     * done of the whole pool. What is picked stays; places still free are filled from {@code eligible}.
     */
    List<String> picked(UUID player, String key, long since, List<String> pool, List<String> eligible, int most) {
        Map<String, Picked> mine = picked.computeIfAbsent(player, id -> new HashMap<>());
        Picked now = mine.get(key);
        if (now == null || now.since != since) {
            Set<String> acc = accepted.get(player);
            if (acc != null) {
                acc.removeIf(pool::contains);
            }
            Set<String> d = done.get(player);
            if (d != null) {
                d.removeIf(pool::contains);
            }
            Map<String, Long> a = at.get(player);
            if (a != null) {
                a.keySet().removeIf(pool::contains);
            }
            Map<String, Integer> c = counts.get(player);
            if (c != null) {
                c.keySet().removeIf(count -> pool.contains(count.substring(0, count.lastIndexOf('#'))));
            }
            now = new Picked(since, List.of());
            mine.put(key, now);
            setDirty();
        }
        List<String> out = new ArrayList<>(now.tasks);
        List<String> left = new ArrayList<>(eligible);
        left.removeAll(out);
        Collections.shuffle(left);
        int free = most - (int) out.stream().filter(pool::contains).count();
        if (free > 0 && !left.isEmpty()) {
            out.addAll(left.subList(0, Math.min(free, left.size())));
            mine.put(key, new Picked(since, out));
            setDirty();
        }
        return out;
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
