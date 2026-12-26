package com.itmecasey.oe.market;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.RaidRules;
import com.itmecasey.oe.deal.Kits;
import com.itmecasey.oe.script.OeApi;
import com.itmecasey.oe.trade.TaskGate;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Reads values, traders, goods, swaps and rules from {@code data/<namespace>/oe/}. What belongs to a mod that is not installed is left out. */
public final class MarketLoader extends SimplePreparableReloadListener<MarketLoader.Files> {
    private static final Logger LOG = LogUtils.getLogger();
    private static volatile Files files = new Files(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
    private static volatile @Nullable Market market;

    record Files(Map<Identifier, Market.ValueFile> values, Map<Identifier, Market.TraderFile> traders, Map<Identifier, Market.GoodsFile> goods, Map<Identifier, Market.SwapFile> swaps,
            Map<Identifier, Market.Rules> rules, Map<Identifier, Market.TaskFile> tasks) {
    }

    /** Built on first use after a reload, because components are read with the registries of the running server. */
    public static Market get(MinecraftServer server) {
        Market now = market;
        if (now == null) {
            now = build(files, server);
            market = now;
        }
        return now;
    }

    /** After a script changed something. */
    public static void invalidate() {
        market = null;
    }

    /** The files of the data packs with what scripts added over them. */
    private static <T> Map<Identifier, T> with(Map<Identifier, T> read, String folder, Codec<T> codec) {
        Map<Identifier, T> all = new LinkedHashMap<>(read);
        OeApi.files().stream().filter(file -> file.folder().equals(folder)).forEach(file -> {
            Identifier id = Identifier.tryParse(file.id());
            if (id == null) {
                LOG.error("A script's {} is not an id", file.id());
                return;
            }
            codec.parse(JsonOps.INSTANCE, JsonParser.parseString(file.json())).resultOrPartial(problem -> LOG.error("{} from a script: {}", id, problem)).ifPresent(parsed -> all.put(id, parsed));
        });
        return all;
    }

    @Override
    protected Files prepare(ResourceManager manager, ProfilerFiller profiler) {
        return new Files(read(manager, "value", Market.ValueFile.CODEC), read(manager, "trader", Market.TraderFile.CODEC), read(manager, "goods", Market.GoodsFile.CODEC),
            read(manager, "swap", Market.SwapFile.CODEC), read(manager, "market", Market.Rules.CODEC), read(manager, "task", Market.TaskFile.CODEC));
    }

    @Override
    protected void apply(Files found, ResourceManager manager, ProfilerFiller profiler) {
        files = found;
        market = null;
    }

    private static <T> Map<Identifier, T> read(ResourceManager manager, String folder, Codec<T> codec) {
        FileToIdConverter names = FileToIdConverter.json("oe/" + folder);
        Map<Identifier, T> found = new TreeMap<>();
        names.listMatchingResources(manager).forEach((file, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).resultOrPartial(problem -> LOG.error("{}: {}", file, problem)).ifPresent(read -> found.put(names.fileToId(file), read));
            } catch (IOException | JsonParseException e) {
                LOG.error("{} cannot be read", file, e);
            }
        });
        return found;
    }

    private static Market build(Files packs, MinecraftServer server) {
        Set<String> own = new HashSet<>();
        OeApi.files().forEach(file -> own.add(file.folder() + " " + file.id()));
        Files files = new Files(with(packs.values, "value", Market.ValueFile.CODEC), with(packs.traders, "trader", Market.TraderFile.CODEC), with(packs.goods, "goods", Market.GoodsFile.CODEC),
            with(packs.swaps, "swap", Market.SwapFile.CODEC), with(packs.rules, "market", Market.Rules.CODEC), packs.tasks);
        // what a script took away, and what it offers itself in place of a data pack's
        Set<String> removed = new HashSet<>();
        OeApi.removed().forEach(gone -> removed.add(gone.trader() + " " + gone.good()));
        Set<String> scripted = new HashSet<>();
        files.goods.forEach((id, file) -> {
            if (own.contains("goods " + id)) {
                file.goods().forEach(good -> scripted.add(file.trader() + " " + good.id()));
            }
        });
        files.swaps.forEach((id, file) -> {
            if (own.contains("swap " + id)) {
                file.swaps().forEach(swap -> scripted.add(file.trader() + " " + swap.id()));
            }
        });
        Map<Identifier, Market.Value> values = new HashMap<>();
        files.values.values().forEach(file -> file.items().forEach((id, entry) -> values.put(id, new Market.Value(file.kind(), entry.value(), entry.rarity(), entry.full()))));
        boolean raid = RaidRules.in(server);
        Market plain = new Market(values, List.of(), files.rules.entrySet().stream().sorted(java.util.Comparator.comparing(e -> !own.contains("market " + e.getKey()))).map(Map.Entry::getValue).findFirst().orElse(Market.EMPTY.rules()));
        List<Market.Trader> traders = new ArrayList<>();
        files.traders.entrySet().stream().filter(e -> e.getValue().with().map(BarelyCoreMods::isLoaded).orElse(true)).sorted(Map.Entry.comparingByValue((a, b) -> Integer.compare(a.order(), b.order()))).forEach(entry -> {
            Identifier id = entry.getKey();
            Set<String> used = new HashSet<>(Set.of(Kits.ID));
            List<Market.Good> goods = new ArrayList<>();
            files.goods.entrySet().stream().filter(e -> e.getValue().trader().equals(id) && e.getValue().without().filter(BarelyCoreMods::isLoaded).isEmpty())
                .flatMap(e -> e.getValue().goods().stream().filter(good -> !removed.contains(id + " " + good.id()) && (own.contains("goods " + e.getKey()) || !scripted.contains(id + " " + good.id())))).forEach(good -> {
                ItemStack item = stack(good.item(), good.components(), good.count(), server);
                if (item.isEmpty() || raid && RaidRules.vanilla(item)) {
                    return;
                }
                double price = good.price().map(Integer::doubleValue).orElseGet(() -> Appraisal.value(plain, item, server.registryAccess()) * item.getCount());
                if (price <= 0 || !used.add(good.id())) {
                    LOG.error("{} of {} has {}", good.id(), id, price <= 0 ? "no price" : "the same id as something else");
                    return;
                }
                goods.add(new Market.Good(good.id(), item, price, good.level(), good.stock(), good.faction()));
            });
            goods.sort(Market.Trader.BY_LEVEL);
            List<Market.Swap> swaps = new ArrayList<>();
            files.swaps.entrySet().stream().filter(e -> e.getValue().trader().equals(id))
                .flatMap(e -> e.getValue().swaps().stream().filter(swap -> !removed.contains(id + " " + swap.id()) && (own.contains("swap " + e.getKey()) || !scripted.contains(id + " " + swap.id())))).forEach(swap -> {
                ItemStack item = stack(swap.item(), swap.components(), swap.count(), server);
                Map<Item, Integer> give = new LinkedHashMap<>();
                swap.give().forEach((what, count) -> BuiltInRegistries.ITEM.getOptional(what).ifPresent(found -> give.put(found, count)));
                if (item.isEmpty() || give.size() < swap.give().size() || give.isEmpty() || raid && (RaidRules.vanilla(item) || give.keySet().stream().anyMatch(what -> RaidRules.vanilla(new ItemStack(what))))) {
                    return;
                }
                if (!used.add(swap.id())) {
                    LOG.error("{} of {} has the same id as something else", swap.id(), id);
                    return;
                }
                double worth = swap.give().entrySet().stream().mapToDouble(e -> values.containsKey(e.getKey()) ? values.get(e.getKey()).value() * e.getValue() : 0).sum();
                swaps.add(new Market.Swap(swap.id(), give, item, swap.level(), swap.stock(), worth));
            });
            swaps.sort((a, b) -> Integer.compare(a.level(), b.level()));
            traders.add(new Market.Trader(id, entry.getValue().wants(), entry.getValue().pays(), entry.getValue().needs().orElse(null), levelNeeds(id, entry.getValue().levelNeeds()), goods, swaps,
                files.tasks.values().stream().filter(file -> file.trader().equals(id) && file.with().stream().allMatch(BarelyCoreMods::isLoaded)).flatMap(file -> file.tasks().stream()).filter(task -> task.with().stream().allMatch(BarelyCoreMods::isLoaded)
                    // what asks for an item that is not there cannot be done
                    && task.goals().stream().allMatch(goal -> goal.item().map(BuiltInRegistries.ITEM::containsKey).orElse(true))).toList(), entry.getValue().insurance(), entry.getValue().insuranceMinutes()));
        });
        validateTasks(traders);
        return new Market(values, traders, plain.rules());
    }

    private static void validateTasks(List<Market.Trader> traders) {
        List<TaskGate.Spec> specs = new ArrayList<>();
        Map<String, Integer> levelNeeds = new HashMap<>();
        for (Market.Trader trader : traders) {
            trader.tasks().forEach(task -> specs.add(new TaskGate.Spec(trader.id().toString(), task.id(), task.after(), task.level(), task.rotation())));
            trader.levelNeeds().forEach((level, taskId) -> levelNeeds.put(taskId, level));
        }
        // Optional mods can omit tasks at runtime, so dangling refs are skipped here while cycles/duplicates/deadlocks are logged.
        List<String> problems = TaskGate.validate(specs, levelNeeds, false);
        problems.forEach(problem -> LOG.error("Task graph problem: {}", problem));
    }

    private static Map<Integer, String> levelNeeds(Identifier trader, Map<String, String> written) {
        Map<Integer, String> levels = new HashMap<>();
        written.forEach((level, quest) -> {
            try {
                levels.put(Integer.parseInt(level), quest);
            } catch (NumberFormatException e) {
                LOG.error("level_needs of {} has {}, which is not a level", trader, level);
            }
        });
        return levels;
    }

    /** Empty when the item is not there, as with a mod that is not installed. */
    public static ItemStack stack(Identifier id, Optional<JsonElement> components, int count, MinecraftServer server) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item.get(), count);
        if (components.isPresent()) {
            var patch = Market.COMPONENTS.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), components.get()).resultOrPartial(problem -> LOG.error("{}: {}", id, problem));
            if (patch.isEmpty()) {
                return ItemStack.EMPTY;
            }
            stack.applyComponents(patch.get());
        }
        return stack;
    }
}
