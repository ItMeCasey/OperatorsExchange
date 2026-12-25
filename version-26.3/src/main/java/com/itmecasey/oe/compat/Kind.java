package com.itmecasey.oe.compat;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeContent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** What there is to look up, laid out the same way in every recipe viewer. Text goes below the slots, except over what is found. */
public enum Kind {
    /** Buying and swapping. */
    TRADE("trade", 3, 2, 1, 1, 2),
    /** What the traders pay. */
    SELL("sell", 1, 1, 4, 4, 5),
    /** What containers, places and free kits hold. */
    FINDS("finds", 0, 0, 36, 9, 1);

    public static final int SLOT = 18;
    public static final int LINE = 10;
    private static final int ARROW = 24;

    public final Identifier id;
    public final int inputs;
    public final int outputs;
    private final int inputColumns;
    private final int inputRows;
    private final int outputColumns;
    private final int lines;

    Kind(String name, int inputColumns, int inputRows, int outputs, int outputColumns, int lines) {
        this.id = Ids.id(name);
        this.inputColumns = inputColumns;
        this.inputRows = inputRows;
        this.inputs = inputColumns * inputRows;
        this.outputs = outputs;
        this.outputColumns = outputColumns;
        this.lines = lines;
    }

    public Component title() {
        return Component.translatable("recipe.oe." + id.getPath());
    }

    public int width() {
        return Math.max(166, outputX(outputColumns - 1) + SLOT + 4);
    }

    public int height() {
        return slotsHeight() + lines * LINE + 4;
    }

    private int slotsHeight() {
        return Math.max(inputRows, (outputs + outputColumns - 1) / outputColumns) * SLOT + 4;
    }

    public int inputX(int slot) {
        return 2 + slot % inputColumns * SLOT;
    }

    public int inputY(int slot) {
        return 2 + slot / inputColumns * SLOT;
    }

    public int arrowX() {
        return inputColumns * SLOT + 8;
    }

    public int outputX(int slot) {
        return (inputs == 0 ? 2 : arrowX() + ARROW + 6) + slot % outputColumns * SLOT;
    }

    public int outputY(int slot) {
        return (this == FINDS ? LINE + 4 : 2) + slot / outputColumns * SLOT;
    }

    public int lineY(int line) {
        return this == FINDS ? 2 : slotsHeight() + line * LINE;
    }

    public ItemStack station() {
        return new ItemStack(OeContent.ITEMS.get(this == FINDS ? "supply_crate" : "radio"));
    }
}
