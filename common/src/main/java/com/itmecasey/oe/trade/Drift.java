package com.itmecasey.oe.trade;

/** How far a price has gone down, as a part of the full price, and when that was. Times are in milliseconds. */
public record Drift(double part, long at) {
    private static final double HOUR = 3_600_000;
    public static final Drift FULL = new Drift(1, 0);

    /** What is left of the drop by now. A clock that was set back changes nothing. */
    public double now(long time, double backPerHour) {
        return Math.min(1, part + Math.max(0, time - at) / HOUR * backPerHour);
    }

    /** How fast the price of one kind of thing falls, for each one sold, and how far at most. */
    public record Rule(double perSale, double lowest) {
        public static final Rule NONE = new Rule(0, 1);

        public Rule {
            if (!(perSale >= 0 && perSale <= 1 && lowest >= 0 && lowest <= 1)) {
                throw new IllegalArgumentException("per_sale and lowest go from 0 to 1");
            }
        }

        double next(double part) {
            return Math.max(Math.min(lowest, part), part - perSale);
        }
    }
}
