package com.itmecasey.oe.trade;

/** Scrip in coins, notes, bands and bundles. Arrays of pieces go from the smallest to the largest. */
public final class Money {
    private static final int[] VALUES = {1, 10, 100, 1000};
    public static final int KINDS = VALUES.length;

    private Money() {
    }

    public static int value(int kind) {
        return VALUES[kind];
    }

    public static long total(int[] pieces) {
        long sum = 0;
        for (int i = 0; i < KINDS; i++) {
            sum += (long) VALUES[i] * pieces[i];
        }
        return sum;
    }

    /** The amount in as few pieces as possible. */
    public static int[] change(long amount) {
        if (amount < 0 || amount / VALUES[KINDS - 1] > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("No change for " + amount);
        }
        int[] out = new int[KINDS];
        for (int i = KINDS - 1; i >= 0; i--) {
            out[i] = (int) (amount / VALUES[i]);
            amount %= VALUES[i];
        }
        return out;
    }

    /** How many of each kind to take so that they are worth at least {@code due}: small ones first, and no piece that is not needed. */
    public static int[] pay(int[] have, long due) {
        if (total(have) < due) {
            throw new IllegalArgumentException("Not enough money");
        }
        int[] take = new int[KINDS];
        long left = due;
        for (int i = 0; i < KINDS && left > 0; i++) {
            take[i] = (int) Math.min(have[i], (left + VALUES[i] - 1) / VALUES[i]);
            left -= (long) take[i] * VALUES[i];
        }
        for (int i = 0; i < KINDS; i++) {
            int spare = (int) Math.min(take[i], -left / VALUES[i]);
            take[i] -= spare;
            left += (long) spare * VALUES[i];
        }
        return take;
    }
}
