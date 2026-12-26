package com.itmecasey.oe.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreWidget;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.HoverInfo;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.oe.deal.TradePayload.Goal;
import com.itmecasey.oe.deal.TradePayload.LockedTask;
import com.itmecasey.oe.deal.TradePayload.Task;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ObjIntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A trader's open tasks and, below them, locked tasks showing what is still required to unlock them. */
final class TaskList extends CoreWidget implements HoverInfo {
    private static final int HEAD = 14;
    private static final int LINE = 10;
    private static final int REWARDS = 20;
    private static final int CHOOSE = 40;
    private static final int BUTTON = 48;
    private static final int ITEM = 16;
    private static final int LOCKED_HEAD = 14;
    private static final int LOCKED_ROW = 22;

    private final Supplier<List<Task>> tasks;
    private final Supplier<List<LockedTask>> locked;
    private final ObjIntConsumer<String> handIn;
    /** What was picked from each task's choice. */
    private final Map<String, Integer> picked = new HashMap<>();
    private final Scroller scroller;
    private int total;
    private boolean dragging;

    TaskList(int x, int y, int width, int height, Component name, Supplier<List<Task>> tasks, Supplier<List<LockedTask>> locked, ObjIntConsumer<String> handIn) {
        super(x, y, width, height, name);
        this.tasks = tasks;
        this.locked = locked;
        this.handIn = handIn;
        this.scroller = new Scroller(() -> total, height - 2, LINE * 2);
        layout();
    }

    private static int height(Task task) {
        return HEAD + 3 + task.goals().size() * LINE + (task.rewards().isEmpty() ? 0 : REWARDS) + (task.choice().isEmpty() ? 0 : REWARDS) + LINE + 4;
    }

    private boolean ready(Task task) {
        Integer choice = picked.get(task.id());
        return task.ready() && (task.choice().isEmpty() || choice != null && choice < task.choice().size());
    }

    private static int rewardsTop(Task task, int top) {
        return top + HEAD + 3 + task.goals().size() * LINE;
    }

    private static int choiceTop(Task task, int top) {
        return rewardsTop(task, top) + (task.rewards().isEmpty() ? 0 : REWARDS);
    }

    /** Which of the choice is at this place, or -1. */
    private int choiceAt(At at, double x, double y) {
        int top = choiceTop(at.task, at.top);
        double in = x - getX() - 9 - CHOOSE;
        int index = (int) Math.floor(in / (ITEM + 4));
        return in >= 0 && y >= top && y < top + ITEM && index < at.task.choice().size() ? index : -1;
    }

    void layout() {
        List<LockedTask> lockedList = locked.get();
        int openHeight = tasks.get().stream().mapToInt(TaskList::height).sum();
        int lockedHeight = lockedList.isEmpty() ? 0 : LOCKED_HEAD + lockedList.size() * LOCKED_ROW + 2;
        total = openHeight + lockedHeight;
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
        return ready(at.task) && x >= barLeft() - BUTTON - 3 && x < barLeft() - 3 && y >= at.top + 2 && y < at.top + 2 + HEAD;
    }

    private LockedTask lockedAt(double x, double y) {
        if (x < getX() + 1 || x >= barLeft() || y < getY() + 1 || y >= getY() + height - 1) {
            return null;
        }
        List<LockedTask> lockedList = locked.get();
        if (lockedList.isEmpty()) {
            return null;
        }
        int top = getY() + 1 - scroller.value() + tasks.get().stream().mapToInt(TaskList::height).sum() + LOCKED_HEAD;
        for (LockedTask one : lockedList) {
            if (y >= top && y < top + LOCKED_ROW) {
                return one;
            }
            top += LOCKED_ROW;
        }
        return null;
    }

    private static Component requirementLine(LockedTask task) {
        String prereqs = String.join(", ", task.after());
        if (task.needsLevel() > 0 && !prereqs.isEmpty()) {
            return Component.translatable("gui.oe.task_locked_both", task.needsLevel(), prereqs);
        }
        if (task.needsLevel() > 0) {
            return Component.translatable("gui.oe.task_locked_level", task.needsLevel());
        }
        return Component.translatable("gui.oe.task_locked_after", prereqs);
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.field(canvas, getX(), getY(), width, height);
        At hovered = at(mouseX, mouseY);
        List<Task> openList = tasks.get();
        List<LockedTask> lockedList = locked.get();
        canvas.enableScissor(getX() + 1, getY() + 1, barLeft(), getY() + height - 1);
        if (openList.isEmpty() && lockedList.isEmpty()) {
            canvas.text(Component.translatable("gui.oe.no_tasks"), getX() + 5, getY() + 5, canvas.color(Color.TEXT_MUTED));
        }
        int top = getY() + 1 - scroller.value();
        for (Task task : openList) {
            int x = getX() + 5;
            canvas.text(task.rotation().isEmpty() ? Component.literal(task.title()) : Component.translatable("gui.oe.task." + task.rotation(), task.title()), x, top + 5, canvas.color(Color.ACCENT));
            if (ready(task)) {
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
            if (!task.rewards().isEmpty()) {
                int itemX = x + 4;
                for (ItemStack reward : task.rewards()) {
                    canvas.item(reward, itemX, y);
                    canvas.itemDecorations(reward, itemX, y);
                    itemX += ITEM + 4;
                }
                y += REWARDS;
            }
            if (!task.choice().isEmpty()) {
                canvas.text(Component.translatable("gui.oe.task_choose"), x + 4, y + 4, canvas.color(Color.TEXT_MUTED));
                for (int i = 0; i < task.choice().size(); i++) {
                    int itemX = x + 4 + CHOOSE + i * (ITEM + 4);
                    if (Integer.valueOf(i).equals(picked.get(task.id()))) {
                        canvas.outline(itemX - 1, y - 1, ITEM + 2, ITEM + 2, canvas.color(Color.ACCENT));
                    }
                    canvas.item(task.choice().get(i), itemX, y);
                    canvas.itemDecorations(task.choice().get(i), itemX, y);
                }
                y += REWARDS;
            }
            int textX = x + 4;
            for (Component reward : words(task)) {
                canvas.text(reward, textX, y, canvas.color(Color.TEXT_MUTED));
                textX += canvas.textWidth(reward) + 10;
            }
            top += height(task);
            canvas.fill(getX() + 4, top - 2, barLeft() - 4, top - 1, canvas.color(Color.TRACK));
        }
        if (!lockedList.isEmpty()) {
            int x = getX() + 5;
            canvas.text(Component.translatable("gui.oe.tasks_locked", lockedList.size()), x, top + 4, canvas.color(Color.TEXT_MUTED));
            top += LOCKED_HEAD;
            for (LockedTask task : lockedList) {
                // Small lock marker in muted charcoal/amber matching the trading theme.
                canvas.fill(x, top + 5, x + 5, top + 9, canvas.color(Color.TEXT_MUTED));
                canvas.outline(x + 1, top + 2, 3, 4, canvas.color(Color.TEXT_MUTED));
                canvas.text(Component.literal(task.title()), x + 9, top + 2, canvas.color(Color.TEXT_MUTED));
                canvas.text(requirementLine(task), x + 9, top + 11, canvas.color(Color.ACCENT) & 0x00FFFFFF | 0xB0000000);
                top += LOCKED_ROW;
                canvas.fill(getX() + 4, top - 1, barLeft() - 4, top, canvas.color(Color.TRACK));
            }
        }
        canvas.disableScissor();
        scroller.draw(canvas, barLeft(), getY() + 1, height - 2);
    }

    /** What a trader says goes over the title, a reward's own tooltip over its item. */
    @Override
    public List<Component> tooltip(int mouseX, int mouseY) {
        At at = at(mouseX, mouseY);
        if (at == null) {
            LockedTask lockedTask = lockedAt(mouseX, mouseY);
            if (lockedTask == null) {
                return List.of();
            }
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(lockedTask.title()));
            if (lockedTask.needsLevel() > 0) {
                tip.add(Component.translatable("gui.oe.task_requires_level", lockedTask.needsLevel()));
            }
            if (!lockedTask.after().isEmpty()) {
                tip.add(Component.translatable("gui.oe.task_requires_task", String.join(", ", lockedTask.after())));
            }
            return tip;
        }
        int choice = choiceAt(at, mouseX, mouseY);
        if (choice >= 0) {
            return new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), at.task.choice().get(choice)));
        }
        int rewards = rewardsTop(at.task, at.top);
        if (!at.task.rewards().isEmpty() && mouseY >= rewards && mouseY < rewards + ITEM) {
            int index = (mouseX - getX() - 9) / (ITEM + 4);
            return mouseX >= getX() + 9 && index < at.task.rewards().size() ? new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), at.task.rewards().get(index))) : List.of();
        }
        return mouseY < at.top + HEAD && !onButton(at, mouseX, mouseY) ? lines(at.task.text()) : List.of();
    }

    /** The rewards that are no items. */
    private static List<Component> words(Task task) {
        List<Component> out = new ArrayList<>();
        if (task.scrip() > 0) {
            out.add(Component.translatable("gui.oe.task_scrip", TradeScreen.number(task.scrip())));
        }
        if (task.standing() > 0) {
            out.add(Component.translatable("gui.oe.task_standing", TradeScreen.number(task.standing())));
        }
        if (task.xp() > 0) {
            out.add(Component.translatable("gui.oe.task_xp", TradeScreen.number(task.xp())));
        }
        out.addAll(task.skills());
        return out;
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
        if (key == MouseKey.LEFT && at != null) {
            int choice = choiceAt(at, x, y);
            if (choice >= 0) {
                picked.put(at.task.id(), choice);
            } else if (onButton(at, x, y)) {
                handIn.accept(at.task.id(), picked.getOrDefault(at.task.id(), 0));
            }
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
