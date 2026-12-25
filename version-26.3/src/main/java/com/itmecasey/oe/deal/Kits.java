package com.itmecasey.oe.deal;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.RaidRules;
import com.itmecasey.oe.find.Finds;
import com.itmecasey.oe.market.Market;
import com.itmecasey.oe.market.MarketLoader;
import com.itmecasey.oe.trade.Account;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

/** What each trader gives away every few hours, so that who lost everything can go on. It comes from a loot table, and no trader takes any of it back. */
public final class Kits {
    /** Its name among the goods of a trader. */
    public static final String ID = "kit";
    /** On everything from a kit that is worth something. */
    public static final DataComponentType<Unit> MARK = DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).build();
    private static final String PARTS = "oa:parts";
    private static final String MARKS = "oa:marks";

    private Kits() {
    }

    static long every() {
        return Math.round(OeConfig.kitHours.get() * 3_600_000);
    }

    public static boolean offered(MinecraftServer server, Identifier trader) {
        // a Raid world gets nothing of vanilla's, which is all a plain kit has
        return every() > 0 && (Finds.exists(server, table(trader, "kit/armory/")) || !RaidRules.in(server) && Finds.exists(server, table(trader, "kit/")));
    }

    static TradePayload.Good shown(Account account, long now) {
        ItemStack icon = new ItemStack(OeContent.ITEMS.get("supply_crate"));
        icon.set(DataComponents.ITEM_NAME, Component.translatable("gui.oe.kit"));
        long wait = account.untilKit(now, every());
        return new TradePayload.Good(ID, List.of(), icon, 0, 1, wait > 0 ? 0 : 1, (int) ((wait + 999) / 1000));
    }

    /** With Operator's Armory its own table, or else the plain one. */
    public static List<ItemStack> draw(ServerPlayer player, Identifier trader) {
        MinecraftServer server = player.level().getServer();
        Identifier armory = table(trader, "kit/armory/");
        List<ItemStack> out = new ArrayList<>();
        Finds.roll(player.level(), Finds.exists(server, armory) ? armory : table(trader, "kit/"), player.position(), player, out);
        boolean raid = RaidRules.in(server);
        out.removeIf(stack -> stack.isEmpty() || raid && RaidRules.vanilla(stack));
        Market market = MarketLoader.get(server);
        out.stream().filter(stack -> market.value(stack) != null).forEach(stack -> mark(stack, server.registryAccess()));
        return out;
    }

    public static boolean marked(ItemStack stack) {
        return stack.has(MARK);
    }

    /** Operator's Armory keeps what is written for a mounted part with that part, so a gun that is taken apart stays marked in all its pieces. */
    private static void mark(ItemStack stack, HolderLookup.Provider registries) {
        stack.set(MARK, Unit.INSTANCE);
        // two worn things of a kind make a new one without the mark, so a weapon from a kit does not wear
        stack.remove(DataComponents.MAX_DAMAGE);
        stack.remove(DataComponents.DAMAGE);
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (DataComponentPatch.CODEC.encodeStart(ops, stack.getComponentsPatch()).getOrThrow() instanceof CompoundTag data && data.contains(PARTS)) {
            CompoundTag marks = data.getCompoundOrEmpty(MARKS).copy();
            parts(data.getCompoundOrEmpty(PARTS), "", marks);
            CompoundTag more = new CompoundTag();
            more.put(MARKS, marks);
            stack.applyComponents(DataComponentPatch.CODEC.parse(ops, more).getOrThrow());
        }
    }

    private static void parts(CompoundTag parts, String path, CompoundTag marks) {
        for (String socket : parts.keySet()) {
            CompoundTag one = marks.getCompoundOrEmpty(path + socket).copy();
            one.put(Ids.id("kit").toString(), new CompoundTag());
            marks.put(path + socket, one);
            parts(parts.getCompoundOrEmpty(socket).getCompoundOrEmpty("parts"), path + socket + "/", marks);
        }
    }

    private static Identifier table(Identifier trader, String folder) {
        return trader.withPrefix(folder);
    }
}
