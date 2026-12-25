package com.itmecasey.oe.trade;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What one trader knows about one player. */
public final class Account {
    private long standing;
    private long stockSince;
    /** When the last kit was taken, or 0. */
    private long kitAt;
    private final Map<String, Integer> taken;
    private final Map<String, Drift> drifts;

    public Account() {
        this(0, 0, 0, Map.of(), Map.of());
    }

    public Account(long standing, long stockSince, long kitAt, Map<String, Integer> taken, Map<String, Drift> drifts) {
        this.standing = standing;
        this.stockSince = stockSince;
        this.kitAt = kitAt;
        this.taken = new HashMap<>(taken);
        this.drifts = new HashMap<>(drifts);
    }

    public long standing() {
        return standing;
    }

    public long stockSince() {
        return stockSince;
    }

    public long kitAt() {
        return kitAt;
    }

    public Map<String, Integer> taken() {
        return taken;
    }

    public Map<String, Drift> drifts() {
        return drifts;
    }

    /** 1 and one more for every step that is reached. */
    public int level(List<Integer> steps) {
        return 1 + (int) steps.stream().filter(step -> standing >= step).count();
    }

    public void earn(long amount) {
        standing += Math.max(0, amount);
    }

    /** The stock is full again a while after the first thing was taken from it. */
    public void refill(long now, long every) {
        if (!taken.isEmpty() && (now - stockSince >= every || now < stockSince)) {
            taken.clear();
        }
    }

    /** Milliseconds until the stock is full again, or 0 when it is. */
    public long untilRefill(long now, long every) {
        return taken.isEmpty() ? 0 : Math.max(0, stockSince + every - now);
    }

    public void takeKit(long now) {
        kitAt = now;
    }

    /** Milliseconds until there is another kit, or 0 when there is one. */
    public long untilKit(long now, long every) {
        return kitAt == 0 || now < kitAt ? 0 : Math.max(0, kitAt + every - now);
    }

    public int left(String good, int stock) {
        return Math.max(0, stock - taken.getOrDefault(good, 0));
    }

    public void take(String good, int count, long now) {
        if (count > 0) {
            if (taken.isEmpty()) {
                stockSince = now;
            }
            taken.merge(good, count, Integer::sum);
        }
    }

    public double part(String item, long now, double backPerHour) {
        return drifts.getOrDefault(item, Drift.FULL).now(now, backPerHour);
    }

    /** Remembers what a sale did, and forgets prices that are back up. */
    public void sold(Sale sale, long now, double backPerHour) {
        sale.parts().forEach((item, part) -> drifts.put(item, new Drift(part, now)));
        drifts.values().removeIf(drift -> drift.now(now, backPerHour) >= 1);
    }
}
