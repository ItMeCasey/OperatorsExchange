package com.itmecasey.oe.trade;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Adds up what a trader pays. Every piece lowers the price of the next one of its kind, so the order and the size of the lots do not matter much and
 * splitting a sale gains nothing. The screen and the server both count with this.
 */
public final class Sale {
    private final ToDoubleFunction<String> before;
    private final Map<String, Double> parts = new HashMap<>();
    private long earned;

    /** {@code before} says how far each item's price is down already. */
    public Sale(ToDoubleFunction<String> before) {
        this.before = before;
    }

    /** What one piece brings. Nothing that is wanted brings less than a coin. */
    public static int price(double value, double share, double part) {
        return value <= 0 || share <= 0 ? 0 : (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.round(value * share * part)));
    }

    public long add(String item, double value, double share, Drift.Rule rule, int count) {
        double part = part(item);
        long sum = 0;
        for (int i = 0; i < count; i++) {
            sum += price(value, share, part);
            part = rule.next(part);
        }
        parts.put(item, part);
        earned += sum;
        return sum;
    }

    public double part(String item) {
        return parts.containsKey(item) ? parts.get(item) : before.applyAsDouble(item);
    }

    /** Every item that was sold, with how far its price is down now. */
    public Map<String, Double> parts() {
        return parts;
    }

    public long earned() {
        return earned;
    }
}
