package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.oe.deal.TradePayload.Goal;
import com.itmecasey.oe.deal.TradePayload.Task;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A trader's open tasks: the title, what is asked and how far it is, the rewards, and a button once it can be handed in. */
final class TaskList extends CoreWidget implements HoverInfo {
    private static final int HEAD = 14;
    private static final int LINE = 10;
    private static final int REWARDS = 20;
    private static final int BUTTON = 48;
    private static final int ITEM = 16;

    private final Supplier<List<Task>> tasks;
    private final Consumer<String> handIn;
    private final Scroller scroller;
    private int total;
    private boolean dragging;

    TaskList(int x, int y, int width, int height, Component name, Supplier<List<Task>> tasks, Consumer<String> handIn) {
        super(x, y, width, height, name);
        this.tasks = tasks;
        this.handIn = handIn;
        this.scroller = new Scroller(() -> total, height - 2, LINE * 2);
        layout();
    }

    private static int height(Task task) {
        return HEAD + 3 + task.goals().size() * LINE + REWARDS;
    }

    void layout() {
        total = tasks.get().stream().mapToInt(TaskList::height).sum();
    }

    void toTop() {
        scroller.to(0);
    }

    private int barLeft() {
        return getX() + width - 1 - Scroller.WIDTH;
    }

    /** The task under the mouse, with where its top is on the screen. */
    private record At(Task task, int top) {
    }

    private At at(double x, double y) {
        if (x < getX() + 1 || x >= barLeft() || y < getY() + 1 || y >= getY() + height - 1) {
            return null;
        }
        int top = getY() + 1 - scroller.value();
        for (Task task : tasks.get()) {
            if (y >= top && y < top + height(task)) {
                return new At(task, top);
            }
            top += height(task);
        }
        return null;
    }

    private boolean onButton(At at, double x, double y) {
        return at.task.ready() && x >= barLeft() - BUTTON - 3 && x < barLeft() - 3 && y >= at.top + 2 && y < at.top + 2 + HEAD;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.field(canvas, getX(), getY(), width, height);
        At hovered = at(mouseX, mouseY);
        canvas.enableScissor(getX() + 1, getY() + 1, barLeft(), getY() + height - 1);
        if (tasks.get().isEmpty()) {
            canvas.text(Component.translatable("gui.oe.no_tasks"), getX() + 5, getY() + 5, canvas.color(Color.TEXT_MUTED));
        }
        int top = getY() + 1 - scroller.value();
        for (Task task : tasks.get()) {
            int x = getX() + 5;
            canvas.text(Component.literal(task.title()), x, top + 5, canvas.color(Color.ACCENT));
            if (task.ready()) {
                int left = barLeft() - BUTTON - 3;
                Panels.button(canvas, left, top + 2, BUTTON, HEAD, true, hovered != null && hovered.task == task && onButton(hovered, mouseX, mouseY));
                Component label = Component.translatable("gui.oe.hand_in");
                canvas.text(label, left + (BUTTON - canvas.textWidth(label)) / 2, top + 5, canvas.color(Color.TEXT));
            }
            int y = top + HEAD + 3;
            for (Goal goal : task.goals()) {
                boolean done = goal.have() >= goal.need();
                Component count = Component.literal(goal.have() + "/" + goal.need());
                canvas.text(goal.label(), x + 4, y, canvas.color(done ? Color.TEXT_MUTED : Color.TEXT));
                canvas.text(count, barLeft() - 5 - canvas.textWidth(count), y, canvas.color(done ? Color.ACCENT : Color.TEXT_MUTED));
                y += LINE;
            }
            int itemX = x + 4;
            for (ItemStack reward : task.rewards()) {
                canvas.item(reward, itemX, y);
                canvas.itemDecorations(reward, itemX, y);
                itemX += ITEM + 4;
            }
            if (task.standing() > 0) {
                Component standing = Component.translatable("gui.oe.task_standing", TradeScreen.number(task.standing()));
                canvas.text(standing, itemX + 4, y + 4, canvas.color(Color.TEXT_MUTED));
                itemX += canvas.textWidth(standing) + 10;
            }
            if (task.xp() > 0) {
                canvas.text(Component.translatable("gui.oe.task_xp", TradeScreen.number(task.xp())), itemX + 4, y + 4, canvas.color(Color.TEXT_MUTED));
            }
            top += height(task);
            canvas.fill(getX() + 4, top - 2, barLeft() - 4, top - 1, canvas.color(Color.TRACK));
        }
        canvas.disableScissor();
        scroller.draw(canvas, barLeft(), getY() + 1, height - 2);
    }

    /** What a trader says goes over the title, a reward's own tooltip over its item. */
    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        At at = at(mouseX, mouseY);
        if (at == null) {
            return List.of();
        }
        int rewards = at.top + HEAD + 3 + at.task.goals().size() * LINE;
        if (mouseY >= rewards && mouseY < rewards + ITEM) {
            int index = (mouseX - getX() - 9) / (ITEM + 4);
            return mouseX >= getX() + 9 && index < at.task.rewards().size() ? new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), at.task.rewards().get(index))) : List.of();
        }
        return mouseY < at.top + HEAD && !onButton(at, mouseX, mouseY) ? lines(at.task.text()) : List.of();
    }

    private static List<Component> lines(String text) {
        List<Component> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + word.length() > 40) {
                out.add(Component.literal(line.toString()));
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        if (!line.isEmpty()) {
            out.add(Component.literal(line.toString()));
        }
        return out;
    }

    @Override
    protected boolean click(double x, double y, MouseKey key) {
        if (key == MouseKey.LEFT && x >= barLeft()) {
            dragging = true;
            scroller.grab(y, getY() + 1, height - 2);
            return true;
        }
        At at = at(x, y);
        if (key == MouseKey.LEFT && at != null && onButton(at, x, y)) {
            handIn.accept(at.task.id());
        }
        return true;
    }

    @Override
    protected void drag(double x, double y) {
        if (dragging) {
            scroller.drag(y, getY() + 1, height - 2);
        }
    }

    @Override
    protected void release() {
        dragging = false;
        scroller.release();
    }

    @Override
    protected boolean scroll(double amount) {
        scroller.wheel(amount);
        return true;
    }
}
