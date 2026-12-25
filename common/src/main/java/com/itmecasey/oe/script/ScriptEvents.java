package com.itmecasey.oe.script;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Logger;

/** Events scripts listen to. A listener that throws is logged as one line and skipped. */
public final class ScriptEvents {
    public static final Set<String> NAMES = Set.of("sell", "buy", "swap", "kit", "level_up", "delivery", "open", "found", "pickup");
    private static final Logger LOG = Logger.getLogger("oe");
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private record Listener(String owner, String name, Consumer<Event> call) {
    }

    /**
     * What a listener receives. {@code trader} is the trader's id, or for open and found the kind of container. {@code item} is what was sold, taken,
     * found or picked up, and {@code count} how many. {@code money} is the scrip that changed hands, and on level_up the new level. Parts that an event has
     * nothing for are empty or 0. For delivery {@code count} is how many stacks arrived.
     */
    public record Event(String name, String player, String trader, String item, int count, long money) {
    }

    private ScriptEvents() {
    }

    static void on(String owner, String name, Consumer<Event> listener) {
        if (!NAMES.contains(name)) {
            throw new IllegalArgumentException("OperatorsExchange: unknown event " + name + ", use one of " + NAMES.stream().sorted().toList());
        }
        LISTENERS.add(new Listener(owner, name, listener));
    }

    /** Drops the listeners one kind of script registered, so that a reload does not stack them. */
    static void clear(String owner) {
        LISTENERS.removeIf(listener -> listener.owner().equals(owner));
    }

    public static void fire(String name, String player, String trader, String item, int count, long money) {
        Event event = new Event(name, player, trader, item, count, money);
        for (Listener listener : LISTENERS) {
            if (listener.name().equals(name)) {
                try {
                    listener.call().accept(event);
                } catch (Throwable e) {
                    // a script can also run out of stack or time, which are errors; only a broken game is passed on
                    if (e instanceof VirtualMachineError && !(e instanceof StackOverflowError)) {
                        throw (VirtualMachineError) e;
                    }
                    LOG.warning("Operator's Exchange: a script listener for " + name + " failed: " + e);
                }
            }
        }
    }
}
